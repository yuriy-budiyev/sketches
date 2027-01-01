/*
 * MIT License
 *
 * Copyright (c) 2024 Yuriy Budiyev
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.github.yuriybudiyev.sketches.core.data.repository

import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combineTransform
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.nonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import androidx.core.database.getStringOrNull
import dagger.hilt.android.qualifiers.ApplicationContext
import com.github.yuriybudiyev.sketches.core.collections.newLinkedHashMap
import com.github.yuriybudiyev.sketches.core.collections.newLinkedHashSet
import com.github.yuriybudiyev.sketches.core.coroutines.di.Dispatcher
import com.github.yuriybudiyev.sketches.core.coroutines.di.Dispatchers
import com.github.yuriybudiyev.sketches.core.data.dao.BookmarksDao
import com.github.yuriybudiyev.sketches.core.data.dao.HiddenBucketsDao
import com.github.yuriybudiyev.sketches.core.data.entity.BookmarkEntity
import com.github.yuriybudiyev.sketches.core.data.entity.HiddenBucketEntity
import com.github.yuriybudiyev.sketches.core.data.model.MediaBookmark
import com.github.yuriybudiyev.sketches.core.data.model.MediaBucket
import com.github.yuriybudiyev.sketches.core.data.model.MediaData
import com.github.yuriybudiyev.sketches.core.data.model.MediaFile
import com.github.yuriybudiyev.sketches.core.data.model.MediaType
import com.github.yuriybudiyev.sketches.core.platform.content.MediaStoreBatchSize
import com.github.yuriybudiyev.sketches.core.platform.content.getContentUri
import com.github.yuriybudiyev.sketches.core.platform.content.getIntOrDefault
import com.github.yuriybudiyev.sketches.core.platform.content.getLongOrDefault
import com.github.yuriybudiyev.sketches.core.platform.content.getMimeType
import com.github.yuriybudiyev.sketches.core.platform.content.getStringOrDefault
import com.github.yuriybudiyev.sketches.core.platform.permissions.media.MediaAccess
import com.github.yuriybudiyev.sketches.core.platform.permissions.media.checkMediaAccess

@Singleton
class MediaRepositoryImpl @Inject constructor(
    @ApplicationContext
    private val appContext: Context,
    @Dispatcher(Dispatchers.Default)
    private val defaultDispatcher: CoroutineDispatcher,
    @Dispatcher(Dispatchers.IO)
    private val ioDispatcher: CoroutineDispatcher,
    private val bookmarksDao: BookmarksDao,
    private val hiddenBucketsDao: HiddenBucketsDao,
): MediaRepository {

    override fun getFiles(): Flow<List<MediaFile>> =
        mediaFilesFlow

    override fun getFilesExcludingHiddenBuckets(): Flow<List<MediaFile>> =
        mediaFilesExcludingHiddenBucketsFlow

    override fun getBookmarks(): Flow<List<MediaFile>> =
        bookmarksFlow

    override fun getBuckets(): Flow<List<MediaBucket>> =
        bucketsFlow

    override fun updateMediaAccess() {
        repositoryScope.launch {
            mediaAccessMutex.withLock {
                val current = mediaAccess
                val updated = appContext.checkMediaAccess()
                mediaAccess = updated
                if (current != updated || updated == MediaAccess.UserSelected) {
                    updateMedia()
                }
            }
        }
    }

    override suspend fun deleteMedia(uris: Collection<Uri>) {
        if (mediaAccess == MediaAccess.None) {
            return
        }
        withContext(ioDispatcher) {
            val chunkSize = uris.size.coerceAtMost(MediaStoreBatchSize)
            val operations = ArrayList<ContentProviderOperation>(chunkSize)
            val contentResolver = appContext.contentResolver
            for (uri in uris) {
                operations.add(ContentProviderOperation.newDelete(uri).build())
                if (operations.size == chunkSize) {
                    @Suppress("RETURN_VALUE_NOT_USED")
                    contentProviderMutex.withLock {
                        if (mediaAccess != MediaAccess.None) {
                            contentResolver.applyBatch(MediaStore.AUTHORITY, operations)
                        }
                    }
                    operations.clear()
                }
            }
            if (operations.isNotEmpty()) {
                @Suppress("RETURN_VALUE_NOT_USED")
                contentProviderMutex.withLock {
                    if (mediaAccess != MediaAccess.None) {
                        contentResolver.applyBatch(MediaStore.AUTHORITY, operations)
                    }
                }
            }
        }
    }

    override suspend fun createBookmark(mediaId: Long) {
        withContext(ioDispatcher) {
            bookmarksDao.upsert(
                BookmarkEntity(
                    mediaId = mediaId,
                    dateAdded = LocalDateTime.now(),
                ),
            )
        }
    }

    override suspend fun deleteBookmarks(mediaIds: Collection<Long>) {
        withContext(ioDispatcher) {
            bookmarksDao.delete(mediaIds)
        }
    }

    override fun getHiddenBuckets(): Flow<Set<Long>> =
        hiddenBucketsFlow

    override suspend fun showBucket(bucketId: Long) {
        withContext(ioDispatcher) {
            hiddenBucketsDao.delete(listOf(bucketId))
        }
    }

    override suspend fun hideBucket(bucketId: Long) {
        withContext(ioDispatcher) {
            hiddenBucketsDao.upsert(HiddenBucketEntity(bucketId))
        }
    }

    private fun updateMedia(
        delayMillis: Long = 0L,
        nonCancellable: Boolean = false,
    ) {
        repositoryScope.launch {
            scheduleAllFilesUpdateMutex.withLock {
                updateAllFilesJob?.cancel()
                if (nonCancellable) {
                    updateAllFilesJob = repositoryScope.launch {
                        nonCancellable {
                            delay(timeMillis = delayMillis)
                            updateMediaImpl()
                        }
                    }
                } else {
                    updateAllFilesJob = repositoryScope.launch {
                        delay(timeMillis = delayMillis)
                        updateMediaImpl()
                    }
                }
            }
        }
    }

    private suspend fun updateMediaImpl() {
        if (mediaAccess == MediaAccess.None) {
            entitiesFlow.emit(emptyList())
            return
        }
        val imageEntities: List<MediaEntity>
        val videoEntities: List<MediaEntity>
        withContext(ioDispatcher) {
            contentProviderMutex.withLock {
                imageEntities = queryMedia(MediaType.Image)
                videoEntities = queryMedia(MediaType.Video)
            }
        }
        val allEntities = ArrayList<MediaEntity>(imageEntities.size + videoEntities.size)
        allEntities.addAll(imageEntities)
        allEntities.addAll(videoEntities)
        allEntities.sortByDescending { entity -> entity.dateAdded }
        entitiesFlow.emit(allEntities)
    }

    private fun queryMedia(mediaType: MediaType): List<MediaEntity> {
        if (mediaAccess == MediaAccess.None) {
            return emptyList()
        }
        val contentUri = mediaType.getContentUri()
        val projection = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.BUCKET_ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                    MediaStore.MediaColumns.DATE_ADDED,
                    MediaStore.MediaColumns.DATE_TAKEN,
                    MediaStore.MediaColumns.MIME_TYPE,
                    MediaStore.MediaColumns.WIDTH,
                    MediaStore.MediaColumns.HEIGHT,
                    MediaStore.MediaColumns.SIZE,
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    MediaStore.MediaColumns.ORIENTATION,
                    MediaStore.MediaColumns.DURATION,
                    MediaStore.MediaColumns.GENERATION_MODIFIED,
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.BUCKET_ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                    MediaStore.MediaColumns.DATE_ADDED,
                    MediaStore.MediaColumns.DATE_MODIFIED,
                    MediaStore.MediaColumns.DATE_TAKEN,
                    MediaStore.MediaColumns.MIME_TYPE,
                    MediaStore.MediaColumns.WIDTH,
                    MediaStore.MediaColumns.HEIGHT,
                    MediaStore.MediaColumns.SIZE,
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    MediaStore.MediaColumns.ORIENTATION,
                    MediaStore.MediaColumns.DURATION,
                )
            }
            else -> {
                when (mediaType) {
                    MediaType.Image ->
                        arrayOf(
                            MediaStore.MediaColumns._ID,
                            MediaStore.MediaColumns.BUCKET_ID,
                            MediaStore.MediaColumns.DISPLAY_NAME,
                            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                            MediaStore.MediaColumns.DATE_ADDED,
                            MediaStore.MediaColumns.DATE_MODIFIED,
                            MediaStore.MediaColumns.DATE_TAKEN,
                            MediaStore.MediaColumns.MIME_TYPE,
                            MediaStore.MediaColumns.WIDTH,
                            MediaStore.MediaColumns.HEIGHT,
                            MediaStore.MediaColumns.SIZE,
                            MediaStore.MediaColumns.DATA,
                            MediaStore.MediaColumns.ORIENTATION,
                        )
                    MediaType.Video ->
                        arrayOf(
                            MediaStore.MediaColumns._ID,
                            MediaStore.MediaColumns.BUCKET_ID,
                            MediaStore.MediaColumns.DISPLAY_NAME,
                            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                            MediaStore.MediaColumns.DATE_ADDED,
                            MediaStore.MediaColumns.DATE_MODIFIED,
                            MediaStore.MediaColumns.DATE_TAKEN,
                            MediaStore.MediaColumns.MIME_TYPE,
                            MediaStore.MediaColumns.WIDTH,
                            MediaStore.MediaColumns.HEIGHT,
                            MediaStore.MediaColumns.SIZE,
                            MediaStore.MediaColumns.DATA,
                            MediaStore.MediaColumns.DURATION,
                        )
                }
            }
        }
        val cursor = appContext.contentResolver.query(contentUri, projection, null, null, null)
            ?: return emptyList()
        cursor.use { cursor ->
            val entities = ArrayList<MediaEntity>(cursor.count)
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_TAKEN)
            val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val pathColumn: Int
            val orientationColumn: Int
            val durationColumn: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                pathColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                orientationColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.ORIENTATION)
                durationColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
            } else {
                pathColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                when (mediaType) {
                    MediaType.Image -> {
                        orientationColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.ORIENTATION)
                        durationColumn = -1
                    }
                    MediaType.Video -> {
                        orientationColumn = -1
                        durationColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
                    }
                }
            }
            val versionColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.GENERATION_MODIFIED)
            } else {
                cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            }
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val bucketId = cursor.getLong(bucketIdColumn)
                val width: Int
                val height: Int
                val orientation = cursor.getIntOrDefault(orientationColumn) { 0 }
                if (orientation == 90 || orientation == 270) {
                    width = cursor.getIntOrDefault(heightColumn) { 0 }
                    height = cursor.getIntOrDefault(widthColumn) { 0 }
                } else {
                    width = cursor.getIntOrDefault(widthColumn) { 0 }
                    height = cursor.getIntOrDefault(heightColumn) { 0 }
                }
                entities.add(
                    MediaEntity(
                        id = id,
                        bucketId = bucketId,
                        path =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                cursor.getStringOrNull(pathColumn)
                            } else {
                                cursor.getStringOrNull(pathColumn)?.let { path ->
                                    val separatorIndex = path.lastIndexOf(File.separatorChar)
                                    if (separatorIndex != -1) {
                                        path.substring(startIndex = 0, endIndex = separatorIndex + 1)
                                    } else {
                                        null
                                    }
                                }
                            },
                        name = cursor.getStringOrDefault(nameColumn) { id.toString() },
                        bucketName = cursor.getStringOrDefault(bucketNameColumn) { bucketId.toString() },
                        dateAdded =
                            LocalDateTime.ofInstant(
                                Instant.ofEpochSecond(cursor.getLong(dateAddedColumn)),
                                ZoneId.systemDefault(),
                            ),
                        dateTaken =
                            if (cursor.isNull(dateTakenColumn)) {
                                null
                            } else {
                                LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(cursor.getLong(dateTakenColumn)),
                                    ZoneId.systemDefault(),
                                )
                            },
                        duration =
                            if (durationColumn == -1 || cursor.isNull(durationColumn)) {
                                null
                            } else {
                                Duration.ofMillis(cursor.getLong(durationColumn))
                            },
                        mediaType = mediaType,
                        mimeType = cursor.getStringOrDefault(mimeTypeColumn) { mediaType.getMimeType() },
                        width = width,
                        height = height,
                        size = cursor.getLongOrDefault(sizeColumn) { 0L },
                        data = MediaData(
                            uri = ContentUris.withAppendedId(contentUri, id).toString(),
                            version = cursor.getLongOrDefault(versionColumn) { MediaData.DefaultVersion },
                        ),
                    ),
                )
            }
            return entities
        }
    }

    private fun startMediaFilesFlow() {
        repositoryScope.launch {
            combineTransform(
                entitiesFlow,
                bookmarksByMediaIdsFlow,
            ) { entities, bookmarks ->
                emit(entities to bookmarks)
            }.collectLatest { [entities, bookmarks] ->
                mediaFilesFlow.emit(
                    entities.mapTo(ArrayList(entities.size)) { entity ->
                        MediaFile(
                            id = entity.id,
                            bucketId = entity.bucketId,
                            path = entity.path,
                            name = entity.name,
                            dateAdded = entity.dateAdded,
                            dateTaken = entity.dateTaken,
                            duration = entity.duration,
                            mediaType = entity.mediaType,
                            mimeType = entity.mimeType,
                            width = entity.width,
                            height = entity.height,
                            size = entity.size,
                            bookmark = bookmarks[entity.id],
                            data = entity.data,
                        )
                    },
                )
            }
        }
    }

    private fun startMediaFilesExcludingHiddenBucketsFlow() {
        repositoryScope.launch {
            combineTransform(
                mediaFilesFlow,
                hiddenBucketsFlow,
            ) { files, hiddenBuckets ->
                emit(files to hiddenBuckets)
            }.collectLatest { [files, hiddenBuckets] ->
                mediaFilesExcludingHiddenBucketsFlow.emit(
                    if (hiddenBuckets.isNotEmpty()) {
                        files.filterTo(ArrayList(files.size)) { file ->
                            !hiddenBuckets.contains(file.bucketId)
                        }.apply {
                            trimToSize()
                        }
                    } else {
                        files
                    },
                )
            }
        }
    }

    private fun startBucketsFlow() {
        repositoryScope.launch {
            combineTransform(
                entitiesFlow,
                hiddenBucketsFlow,
            ) { entities, hiddenBuckets ->
                emit(entities to hiddenBuckets)
            }.collectLatest { [entities, hiddenBuckets] ->
                val bucketsInfo = newLinkedHashMap<Long, MediaBucketInfo>(entities.size)
                for (entity in entities) {
                    val bucketId = entity.bucketId
                    val bucketInfo = bucketsInfo.getOrPut(bucketId) {
                        MediaBucketInfo(
                            id = bucketId,
                            name = entity.bucketName,
                            coverData = entity.data,
                            coverDateAdded = entity.dateAdded,
                            size = 0,
                        )
                    }
                    bucketInfo.size++
                }
                val buckets = ArrayList<MediaBucket>(bucketsInfo.size)
                for ([_, bucketInfo] in bucketsInfo) {
                    val bucketId = bucketInfo.id
                    buckets.add(
                        MediaBucket(
                            id = bucketId,
                            name = bucketInfo.name,
                            size = bucketInfo.size,
                            coverData = bucketInfo.coverData,
                            coverDateAdded = bucketInfo.coverDateAdded,
                            isHidden = hiddenBuckets.contains(bucketId),
                        ),
                    )
                }
                bucketsFlow.emit(buckets)
            }
        }
    }

    private fun startBookmarksFlow() {
        repositoryScope.launch {
            mediaFilesFlow.collectLatest { files ->
                bookmarksFlow.emit(
                    files
                        .filterTo(ArrayList(files.size)) { file -> file.bookmark != null }
                        .apply { sortByDescending { file -> file.bookmark!!.dateAdded } }
                        .apply { trimToSize() },
                )
            }
        }
    }

    private fun startBookmarksByMediaIdsFlow() {
        repositoryScope.launch {
            bookmarksDao.getAll().collectLatest { entities ->
                val bookmarks = newLinkedHashMap<Long, MediaBookmark>(entities.size)
                for (entity in entities) {
                    val mediaId = entity.mediaId
                    bookmarks[mediaId] = MediaBookmark(
                        mediaId = mediaId,
                        dateAdded = entity.dateAdded,
                    )
                }
                bookmarksByMediaIdsFlow.emit(bookmarks)
            }
        }
    }

    private fun startBookmarksGarbageCollection() {
        repositoryScope.launch {
            entitiesFlow.collectLatest { entities ->
                if (mediaAccess == MediaAccess.None) {
                    return@collectLatest
                }
                val entitiesIds =
                    entities.mapTo(newLinkedHashSet(entities.size)) { entity -> entity.id }
                val bookmarksByMediaIds = bookmarksByMediaIdsFlow.first()
                val bookmarksToDelete = bookmarksByMediaIds.asSequence()
                    .filter { [mediaId, _] -> !entitiesIds.contains(mediaId) }
                    .map { [mediaId, _] -> mediaId }
                    .toCollection(ArrayList(bookmarksByMediaIds.size))
                    .apply { trimToSize() }
                if (bookmarksToDelete.isNotEmpty()) {
                    withContext(ioDispatcher) {
                        bookmarksDao.delete(bookmarksToDelete)
                    }
                }
            }
        }
    }

    private fun startHiddenBucketsFlow() {
        repositoryScope.launch {
            hiddenBucketsDao.getAll().collectLatest { entities ->
                hiddenBucketsFlow.emit(
                    entities.mapTo(newLinkedHashSet(entities.size)) { entity -> entity.bucketId },
                )
            }
        }
    }

    private fun startHiddenBucketsGarbageCollection() {
        repositoryScope.launch {
            entitiesFlow.collectLatest { entities ->
                if (mediaAccess == MediaAccess.None) {
                    return@collectLatest
                }
                val bucketsIds =
                    entities.mapTo(newLinkedHashSet(entities.size)) { entity -> entity.bucketId }
                val hiddenBuckets = hiddenBucketsFlow.first()
                val hiddenBucketsToDelete = hiddenBuckets
                    .filterTo(ArrayList(hiddenBuckets.size)) { bucketId ->
                        !bucketsIds.contains(bucketId)
                    }
                    .apply { trimToSize() }
                if (hiddenBucketsToDelete.isNotEmpty()) {
                    withContext(ioDispatcher) {
                        hiddenBucketsDao.delete(hiddenBucketsToDelete)
                    }
                }
            }
        }
    }

    private val repositoryScope: CoroutineScope =
        CoroutineScope(defaultDispatcher + SupervisorJob())

    private val entitiesFlow: MutableSharedFlow<List<MediaEntity>> =
        cachingMutableSharedFlow()

    private val mediaFilesFlow: MutableSharedFlow<List<MediaFile>> =
        cachingMutableSharedFlow()

    private val mediaFilesExcludingHiddenBucketsFlow: MutableSharedFlow<List<MediaFile>> =
        cachingMutableSharedFlow()

    private val bucketsFlow: MutableSharedFlow<List<MediaBucket>> =
        cachingMutableSharedFlow()

    private val bookmarksFlow: MutableSharedFlow<List<MediaFile>> =
        cachingMutableSharedFlow()

    private val bookmarksByMediaIdsFlow: MutableSharedFlow<Map<Long, MediaBookmark>> =
        cachingMutableSharedFlow()

    private val hiddenBucketsFlow: MutableSharedFlow<Set<Long>> =
        cachingMutableSharedFlow()

    @Volatile
    private var updateAllFilesJob: Job? = null

    private val scheduleAllFilesUpdateMutex: Mutex = Mutex()

    @Volatile
    private var mediaAccess: MediaAccess = appContext.checkMediaAccess()

    private val mediaAccessMutex: Mutex = Mutex()

    private val contentProviderMutex: Mutex = Mutex()

    init {
        startMediaFilesFlow()
        startMediaFilesExcludingHiddenBucketsFlow()
        startBucketsFlow()
        startBookmarksFlow()
        startBookmarksByMediaIdsFlow()
        startBookmarksGarbageCollection()
        startHiddenBucketsFlow()
        startHiddenBucketsGarbageCollection()
        updateMedia(nonCancellable = true)
        val mediaObserver = MediaObserver()
        with(appContext.contentResolver) {
            registerContentObserver(
                MediaType.Image.getContentUri(),
                true,
                mediaObserver,
            )
            registerContentObserver(
                MediaType.Video.getContentUri(),
                true,
                mediaObserver,
            )
        }
    }

    companion {

        private const val MediaUpdateInterval: Long = 1500L

        private fun <T> cachingMutableSharedFlow(): MutableSharedFlow<T> =
            MutableSharedFlow(
                replay = 1,
                extraBufferCapacity = 0,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
    }

    private data class MediaEntity(
        val id: Long,
        val bucketId: Long,
        val path: String?,
        val name: String,
        val bucketName: String,
        val dateAdded: LocalDateTime,
        val dateTaken: LocalDateTime?,
        val duration: Duration?,
        val mediaType: MediaType,
        val mimeType: String,
        val width: Int,
        val height: Int,
        val size: Long,
        val data: MediaData,
    )

    private data class MediaBucketInfo(
        val id: Long,
        val name: String,
        val coverData: MediaData,
        val coverDateAdded: LocalDateTime,
        var size: Int,
    )

    private inner class MediaObserver: ContentObserver(Handler(Looper.getMainLooper())) {

        override fun onChange(selfChange: Boolean) {
            val currentCallTime = SystemClock.uptimeMillis()
            if (currentCallTime - lastCallTime > MediaUpdateInterval) {
                lastCallTime = currentCallTime
                updateMedia(nonCancellable = true)
            } else {
                updateMedia(delayMillis = MediaUpdateInterval)
            }
        }

        private var lastCallTime: Long = 0L
    }
}
