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

package com.github.yuriybudiyev.sketches.core.ui.components.media

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatterBuilder
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlinx.parcelize.Parcelize
import android.os.Parcelable
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.collection.MutableLongLongMap
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.packInts
import androidx.compose.ui.util.unpackInt1
import androidx.compose.ui.util.unpackInt2
import com.github.yuriybudiyev.sketches.R
import com.github.yuriybudiyev.sketches.core.data.model.MediaBucket
import com.github.yuriybudiyev.sketches.core.data.model.MediaData
import com.github.yuriybudiyev.sketches.core.data.model.MediaFile
import com.github.yuriybudiyev.sketches.core.data.model.MediaType
import com.github.yuriybudiyev.sketches.core.text.capitalizeFirstChar
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultAnimateItem
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesLazyGrid
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.solidColorBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.withHighTransparency
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency
import com.github.yuriybudiyev.sketches.core.ui.graphics.withMediumTransparency
import com.github.yuriybudiyev.sketches.core.ui.utils.mainAxis
import com.github.yuriybudiyev.sketches.core.ui.utils.scrollToItem

@Immutable
sealed interface SketchesMediaGridItemKey: Parcelable {

    @Parcelize
    @Immutable
    data class Date(val id: Long): SketchesMediaGridItemKey {

        constructor(year: Int, month: Int): this(packInts(year, month))
    }

    @Parcelize
    @Immutable
    data class File(val id: Long): SketchesMediaGridItemKey

    @Parcelize
    @Immutable
    data class Bucket(val id: Long): SketchesMediaGridItemKey
}

@Immutable
sealed interface SketchesMediaGridItemContentType {

    val id: Long
    val isSelectable: Boolean

    @Immutable
    data object Date: SketchesMediaGridItemContentType {

        override val id: Long = 1000L
        override val isSelectable: Boolean = false
    }

    @Immutable
    data object File: SketchesMediaGridItemContentType {

        override val id: Long = 2000L
        override val isSelectable: Boolean = true
    }

    @Immutable
    data object Bucket: SketchesMediaGridItemContentType {

        override val id: Long = 3000L
        override val isSelectable: Boolean = true
    }
}

@Immutable
sealed interface SketchesMediaGridItemSpan {

    context(scope: LazyGridItemSpanScope)
    fun get(): GridItemSpan

    @Immutable
    data object Line: SketchesMediaGridItemSpan {

        context(scope: LazyGridItemSpanScope)
        override fun get(): GridItemSpan =
            GridItemSpan(scope.maxLineSpan)
    }

    @Immutable
    data object Single: SketchesMediaGridItemSpan {

        context(scope: LazyGridItemSpanScope)
        override fun get(): GridItemSpan =
            GridItemSpan(1)
    }
}

@Immutable
sealed interface SketchesMediaGridItem {

    val key: SketchesMediaGridItemKey

    val span: SketchesMediaGridItemSpan

    val contentType: SketchesMediaGridItemContentType

    @Immutable
    data class Date(val date: LocalDate): SketchesMediaGridItem {

        override val key: SketchesMediaGridItemKey =
            SketchesMediaGridItemKey.Date(date.year, date.monthValue)

        override val span: SketchesMediaGridItemSpan =
            SketchesMediaGridItemSpan.Line

        override val contentType: SketchesMediaGridItemContentType =
            SketchesMediaGridItemContentType.Date
    }

    @Immutable
    data class File(val file: MediaFile): SketchesMediaGridItem {

        override val key: SketchesMediaGridItemKey =
            SketchesMediaGridItemKey.File(file.id)

        override val span: SketchesMediaGridItemSpan =
            SketchesMediaGridItemSpan.Single

        override val contentType: SketchesMediaGridItemContentType =
            SketchesMediaGridItemContentType.File
    }

    @Immutable
    data class Bucket(val bucket: MediaBucket): SketchesMediaGridItem {

        override val key: SketchesMediaGridItemKey =
            SketchesMediaGridItemKey.Bucket(bucket.id)

        override val span: SketchesMediaGridItemSpan =
            SketchesMediaGridItemSpan.Single

        override val contentType: SketchesMediaGridItemContentType =
            SketchesMediaGridItemContentType.Bucket
    }
}

@Composable
fun rememberSketchesMediaGridState(
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
): SketchesMediaGridState =
    remember { //TODO: saveable
        SketchesMediaGridStateImpl(
            initialFirstVisibleItemIndex,
            initialFirstVisibleItemScrollOffset,
        )
    }

sealed interface SketchesMediaGridState

private class SketchesMediaGridStateImpl(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
): SketchesMediaGridState {

    val lazyGridState: LazyGridState =
        LazyGridState(
            firstVisibleItemIndex,
            firstVisibleItemScrollOffset,
        )

    private inline fun getSize(contentType: SketchesMediaGridItemContentType): IntSize =
        IntSize(sizes.getOrDefault(contentType.id, IntSize.Zero.packedValue))

    /**
     * LazyGrid slot sizes may differ by one pixel when using
     * either [androidx.compose.foundation.lazy.grid.GridCells.Fixed]
     * or [androidx.compose.foundation.lazy.grid.GridCells.Adaptive],
     * we only need the larger ones to the compute scroll distance along the main axis.
     *
     * See [androidx.compose.foundation.lazy.grid.calculateCellsCrossAxisSizeImpl].
     */
    fun setSize(contentType: SketchesMediaGridItemContentType, size: IntSize) {
        val contentTypeId = contentType.id
        val newValue = size.packedValue
        val oldValue = sizes.getOrDefault(contentTypeId, IntSize.Zero.packedValue)
        val d1 = unpackInt1(newValue) - unpackInt1(oldValue)
        val d2 = unpackInt2(newValue) - unpackInt2(oldValue)
        if ((d1 != 0 && d1 != -1) || (d2 != 0 && d2 != -1)) {
            sizes.put(contentTypeId, newValue)
        }
    }

    fun setItems(items: List<SketchesMediaGridItem>?) {
        this.items = items
    }

    private val sizes: MutableLongLongMap = MutableLongLongMap()
    private var items: List<SketchesMediaGridItem>? = null
}

@Composable
fun SketchesMediaGrid(
    items: List<SketchesMediaGridItem>,
    selectedItems: SnapshotStateSet<Long>,
    onItemClick: (index: Int, item: SketchesMediaGridItem) -> Unit,
    modifier: Modifier = Modifier,
    state: SketchesMediaGridState = rememberSketchesMediaGridState(),
    overlayTop: Boolean = false,
    overlayBottom: Boolean = false,
) {
    require(state is SketchesMediaGridStateImpl) {
        "State should be obtained only by call to rememberSketchesMediaGridState"
    }
    DisposableEffect(state, items) {
        state.setItems(items)
        onDispose {
            state.setItems(null)
        }
    }
    val items by rememberUpdatedState(items)
    val selectedItems by rememberUpdatedState(selectedItems)
    val onItemClick by rememberUpdatedState(onItemClick)
    SketchesLazyGrid(
        modifier = modifier,
        state = state.lazyGridState,
        overlayTop = overlayTop,
        overlayBottom = overlayBottom,
    ) {
        items(
            count = items.size,
            key = { index -> items[index].key },
            span = { index -> items[index].span.get() },
            contentType = { index -> items[index].contentType },
        ) { index ->
            val item = items[index]
            when (item) {
                is SketchesMediaGridItem.Date -> {
                    DateItem(
                        date = item.date,
                        modifier = Modifier
                            .defaultAnimateItem()
                            .onSizeChanged { size ->
                                state.setSize(item.contentType, size)
                            },
                    )
                }
                is SketchesMediaGridItem.File -> {
                    val file by rememberUpdatedState(item.file)
                    val fileSelected by remember { computedStateOf { selectedItems.contains(file.id) } }
                    MediaFileItem(
                        data = file.data,
                        mediaType = file.mediaType,
                        isSelected = fileSelected,
                        onLongClick = {
                            startSelection(selectedItems, file.id)
                        },
                        onClick = {
                            processSelection(selectedItems, file.id) {
                                onItemClick(index, item)
                            }
                        },
                        modifier = Modifier
                            .defaultAnimateItem()
                            .onSizeChanged { size ->
                                state.setSize(item.contentType, size)
                            },
                    )
                }
                is SketchesMediaGridItem.Bucket -> {
                    val bucket by rememberUpdatedState(item.bucket)
                    val bucketSelected by remember { computedStateOf { selectedItems.contains(bucket.id) } }
                    MediaBucketItem(
                        name = bucket.name,
                        size = bucket.size,
                        coverData = bucket.coverData,
                        isHidden = bucket.isHidden,
                        isSelected = bucketSelected,
                        onLongClick = {
                            startSelection(selectedItems, bucket.id)
                        },
                        onClick = {
                            processSelection(selectedItems, bucket.id) {
                                onItemClick(index, item)
                            }
                        },
                        modifier = Modifier
                            .defaultAnimateItem()
                            .onSizeChanged { size ->
                                state.setSize(item.contentType, size)
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun SketchesMediaFilesGrid(
    files: List<MediaFile>,
    selectedFiles: SnapshotStateSet<Long>,
    onItemClick: (index: Int, file: MediaFile) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    overlayTop: Boolean = false,
    overlayBottom: Boolean = false,
) {
    val files by rememberUpdatedState(files)
    val selectedFiles by rememberUpdatedState(selectedFiles)
    val onItemClick by rememberUpdatedState(onItemClick)
    SketchesLazyGrid(
        modifier = modifier,
        state = state,
        overlayTop = overlayTop,
        overlayBottom = overlayBottom,
    ) {
        items(
            count = files.size,
            key = { index -> SketchesMediaGridItemKey.File(id = files[index].id) },
            span = { SketchesMediaGridItemSpan.Single.get() },
            contentType = { SketchesMediaGridItemContentType.File },
        ) { index ->
            val file by rememberUpdatedState(files[index])
            val fileSelected by remember { computedStateOf { selectedFiles.contains(file.id) } }
            MediaFileItem(
                data = file.data,
                mediaType = file.mediaType,
                isSelected = fileSelected,
                onLongClick = {
                    startSelection(selectedFiles, file.id)
                },
                onClick = {
                    processSelection(selectedFiles, file.id) {
                        onItemClick(index, file)
                    }
                },
                modifier = Modifier.defaultAnimateItem(),
            )
        }
    }
}

@Composable
fun rememberSketchesGroupingByMonthMediaFilesGridSpec(): SketchesGroupingByMonthMediaFilesGridSpec =
    rememberSaveable(saver = SketchesGroupingByMonthMediaFilesGridSpecSaver) {
        SketchesGroupingByMonthMediaFilesGridSpec()
    }

@Composable
fun SketchesGroupingByMonthMediaFilesGrid(
    files: List<MediaFile>,
    selectedFiles: SnapshotStateSet<Long>,
    onItemClick: (index: Int, file: MediaFile) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    spec: SketchesGroupingByMonthMediaFilesGridSpec = rememberSketchesGroupingByMonthMediaFilesGridSpec(),
    overlayTop: Boolean = false,
    overlayBottom: Boolean = false,
) {
    val files by rememberUpdatedState(files)
    val selectedFiles by rememberUpdatedState(selectedFiles)
    val onItemClick by rememberUpdatedState(onItemClick)
    SketchesLazyGrid(
        modifier = modifier,
        state = state,
        overlayTop = overlayTop,
        overlayBottom = overlayBottom,
    ) {
        val size = files.size
        if (size > 0) {
            var index = 0
            var date = files[0].dateAdded
            while (index < size) {
                var groupSize = 0
                var nextDate = files[index].dateAdded
                while (date.year == nextDate.year && date.monthValue == nextDate.monthValue) {
                    groupSize++
                    if (index + groupSize > size - 1) {
                        break
                    }
                    nextDate = files[index + groupSize].dateAdded
                }
                val groupDate = date
                date = nextDate
                val groupOffset = index
                index += groupSize
                item(
                    key = SketchesMediaGridItemKey.Date(
                        year = groupDate.year,
                        month = groupDate.monthValue,
                    ),
                    span = { SketchesMediaGridItemSpan.Line.get() },
                    contentType = SketchesMediaGridItemContentType.Date,
                ) {
                    DateItem(
                        date = groupDate.toLocalDate(),
                        modifier = Modifier
                            .defaultAnimateItem()
                            .onSizeChanged { size ->
                                spec.dateItemSize = size
                            },
                    )
                }
                items(
                    count = groupSize,
                    key = { index -> SketchesMediaGridItemKey.File(files[index + groupOffset].id) },
                    span = { SketchesMediaGridItemSpan.Single.get() },
                    contentType = { SketchesMediaGridItemContentType.File },
                ) { index ->
                    val fileIndex = index + groupOffset
                    val file by rememberUpdatedState(files[fileIndex])
                    val fileSelected by remember { computedStateOf { selectedFiles.contains(file.id) } }
                    MediaFileItem(
                        data = file.data,
                        mediaType = file.mediaType,
                        isSelected = fileSelected,
                        onLongClick = {
                            startSelection(selectedFiles, file.id)
                        },
                        onClick = {
                            processSelection(selectedFiles, file.id) {
                                onItemClick(index, file)
                            }
                        },
                        modifier = Modifier
                            .defaultAnimateItem()
                            .onSizeChanged { size ->
                                spec.fileItemSize = size
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun SketchesMediaBucketsGrid(
    buckets: List<MediaBucket>,
    selectedBuckets: SnapshotStateSet<Long>,
    onItemClick: (index: Int, bucket: MediaBucket) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    overlayTop: Boolean = false,
    overlayBottom: Boolean = false,
) {
    val buckets by rememberUpdatedState(buckets)
    val selectedBuckets by rememberUpdatedState(selectedBuckets)
    val onItemClick by rememberUpdatedState(onItemClick)
    SketchesLazyGrid(
        modifier = modifier,
        state = state,
        overlayTop = overlayTop,
        overlayBottom = overlayBottom,
    ) {
        items(
            count = buckets.size,
            key = { index -> SketchesMediaGridItemKey.Bucket(id = buckets[index].id) },
            span = { SketchesMediaGridItemSpan.Single.get() },
            contentType = { SketchesMediaGridItemContentType.Bucket },
        ) { index ->
            val bucket by rememberUpdatedState(buckets[index])
            val bucketSelected by remember { computedStateOf { selectedBuckets.contains(bucket.id) } }
            MediaBucketItem(
                name = bucket.name,
                size = bucket.size,
                coverData = bucket.coverData,
                isHidden = bucket.isHidden,
                isSelected = bucketSelected,
                onLongClick = {
                    startSelection(selectedBuckets, bucket.id)
                },
                onClick = {
                    processSelection(selectedBuckets, bucket.id) {
                        onItemClick(index, bucket)
                    }
                },
                modifier = Modifier.defaultAnimateItem(),
            )
        }
    }
}

@Composable
private fun DateItem(
    date: LocalDate,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current
    val dateFormatterMonth = remember(locale) {
        DateTimeFormatterBuilder()
            .appendText(
                ChronoField.MONTH_OF_YEAR,
                TextStyle.FULL_STANDALONE,
            )
            .toFormatter(locale.platformLocale)
    }
    val dateFormatterMonthYear = remember(locale) {
        DateTimeFormatterBuilder()
            .appendText(
                ChronoField.MONTH_OF_YEAR,
                TextStyle.FULL_STANDALONE,
            )
            .appendLiteral(' ')
            .appendText(
                ChronoField.YEAR,
                TextStyle.FULL_STANDALONE,
            )
            .toFormatter(locale.platformLocale)
    }
    val colorScheme = MaterialTheme.colorScheme
    Text(
        text = if (LocalDate.now().year == date.year) {
            dateFormatterMonth.format(date).capitalizeFirstChar()
        } else {
            dateFormatterMonthYear.format(date).capitalizeFirstChar()
        },
        modifier = modifier
            .solidColorBackground(colorScheme.background)
            .padding(
                start = 4.dp,
                top = 8.dp,
                end = 4.dp,
                bottom = 0.dp,
            ),
        color = colorScheme.onBackground,
        fontSize = 16.sp,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
    )
}

@Composable
private fun MediaFileItem(
    data: MediaData,
    mediaType: MediaType,
    isSelected: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val dimens = LocalDimens.current
    Box(
        modifier = modifier
            .aspectRatio(ratio = 1F)
            .border(
                width = dimens.mediaItemBorderThickness,
                color = if (isSelected) {
                    colorScheme.onBackground.withLowTransparency()
                } else {
                    colorScheme.onBackground.withHighTransparency()
                },
                shape = RectangleShape,
            )
            .clipToBounds()
            .combinedClickable(
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        SketchesThumbnailAsyncImage(
            data = data,
            contentDescription = stringResource(
                id = when (mediaType) {
                    MediaType.Image -> R.string.image
                    MediaType.Video -> R.string.video
                },
            ),
            modifier = Modifier.matchParentSize(),
        )
        if (isSelected) {
            ItemSelectionMarker(modifier = Modifier.matchParentSize())
        }
        if (mediaType == MediaType.Video) {
            ItemIcon(
                iconRes = R.drawable.ic_video,
                descriptionRes = R.string.video,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun MediaBucketItem(
    name: String,
    size: Int,
    coverData: MediaData,
    isHidden: Boolean,
    isSelected: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val dimens = LocalDimens.current
    Column(
        modifier = modifier
            .clipToBounds()
            .combinedClickable(
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio = 1F)
                .border(
                    width = dimens.mediaItemBorderThickness,
                    color = if (isSelected) {
                        colorScheme.onBackground.withLowTransparency()
                    } else {
                        colorScheme.onBackground.withHighTransparency()
                    },
                    shape = RectangleShape,
                )
                .clipToBounds(),
        ) {
            SketchesThumbnailAsyncImage(
                data = coverData,
                contentDescription = stringResource(R.string.bucket_cover),
                modifier = Modifier.matchParentSize(),
            )
            if (isSelected) {
                ItemSelectionMarker(modifier = Modifier.matchParentSize())
            }
            if (isHidden) {
                ItemIcon(
                    iconRes = R.drawable.ic_bucket_hidden,
                    descriptionRes = R.string.hidden_bucket,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Text(
            text = name,
            modifier = Modifier.padding(
                start = 4.dp,
                top = 4.dp,
                end = 4.dp,
                bottom = 0.dp,
            ),
            color = colorScheme.onBackground,
            fontSize = 16.sp,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
        Text(
            text = size.toString(),
            modifier = Modifier.padding(
                start = 4.dp,
                top = 0.dp,
                end = 4.dp,
                bottom = 4.dp,
            ),
            color = colorScheme.onBackground,
            fontSize = 14.sp,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}

@Composable
private fun ItemSelectionMarker(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .solidColorBackground(colorScheme.background.withMediumTransparency()),
        )
        ItemIcon(
            iconRes = R.drawable.ic_media_selected,
            descriptionRes = R.string.selected,
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

@Composable
private fun ItemIcon(
    @DrawableRes
    iconRes: Int,
    @StringRes
    descriptionRes: Int,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val dimens = LocalDimens.current
    Icon(
        painter = painterResource(iconRes),
        contentDescription = stringResource(descriptionRes),
        tint = colorScheme.onBackground,
        modifier = modifier
            .padding(all = dimens.mediaGridIconPadding)
            .dropShadow(
                shape = CircleShape,
                shadow = Shadow(
                    radius = dimens.shadowBlurRadius,
                    color = colorScheme.background.withLowTransparency(),
                ),
            ),
    )
}

/**
 * For [SketchesGroupingByMonthMediaFilesGrid] only
 */
suspend fun LazyGridState.fastAnimateScrollToStartWithMonthGroups(
    spec: SketchesGroupingByMonthMediaFilesGridSpec,
    files: List<MediaFile>,
) {
    if (layoutInfo.totalItemsCount == 0) {
        return
    }
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) {
        return
    }
    val dateItemSize = spec.dateItemSize.mainAxis(layoutInfo.orientation)
    val fileItemSize = spec.fileItemSize.mainAxis(layoutInfo.orientation)
    val scrollThreshold = layoutInfo.viewportSize.mainAxis(layoutInfo.orientation)
    val maxSpan = layoutInfo.maxSpan
    val itemSpacing = layoutInfo.mainAxisItemSpacing
    var scrollIndex = 0
    var scrollAmount = 0
    val filesSize = files.size
    if (filesSize == 0) {
        return
    }
    var fileIndex = 0
    var fileDate = files[0].dateAdded
    scrollLoop@ while (fileIndex < filesSize) {
        var groupSize = 0
        var nextDate = files[fileIndex].dateAdded
        while (fileDate.year == nextDate.year && fileDate.monthValue == nextDate.monthValue) {
            groupSize++
            if (fileIndex + groupSize > filesSize - 1) {
                break
            }
            nextDate = files[fileIndex + groupSize].dateAdded
        }
        if (scrollIndex >= firstVisibleItemIndex) {
            break@scrollLoop
        }
        scrollIndex++
        scrollAmount += dateItemSize + itemSpacing
        if (scrollIndex >= firstVisibleItemIndex) {
            break@scrollLoop
        }
        repeat(groupSize / maxSpan) {
            scrollAmount += fileItemSize + itemSpacing
            scrollIndex += maxSpan
            if (scrollAmount >= scrollThreshold || scrollIndex >= firstVisibleItemIndex) {
                break@scrollLoop
            }
        }
        val remainder = groupSize % maxSpan
        if (remainder > 0) {
            scrollAmount += fileItemSize + itemSpacing
            scrollIndex += remainder
        }
        if (scrollAmount >= scrollThreshold || scrollIndex >= firstVisibleItemIndex) {
            break@scrollLoop
        }
        fileDate = nextDate
        fileIndex += groupSize
    }
    if (firstVisibleItemIndex > scrollIndex) {
        scrollToItem(index = scrollIndex)
    } else {
        scrollAmount += firstVisibleItemScrollOffset
    }
    animateScrollBy(
        value = -scrollAmount.toFloat(),
        animationSpec = defaultAnimationSpec(),
    )
}

/**
 * For [SketchesGroupingByMonthMediaFilesGrid] only
 */
suspend inline fun LazyGridState.scrollToItemWithMonthGroups(
    files: Collection<MediaFile>,
    snapToClosestEdge: Boolean,
    predicate: (index: Int, file: MediaFile) -> Boolean,
) {
    contract {
        callsInPlace(predicate, InvocationKind.UNKNOWN)
    }
    if (files.isEmpty()) {
        return
    }
    var offset = 0
    var fileIndex = -1
    var previousDate = LocalDateTime.MAX
    for ([index, file] in files.withIndex()) {
        val currentDate = file.dateAdded
        if (previousDate.year != currentDate.year || previousDate.monthValue != currentDate.monthValue) {
            offset++
        }
        if (predicate(index, file)) {
            fileIndex = index
            break
        }
        previousDate = currentDate
    }
    if (fileIndex != -1) {
        scrollToItem(
            index = fileIndex + offset,
            contentType = SketchesMediaGridItemContentType.File,
            snapToClosestEdge = snapToClosestEdge,
            onlyIfItemAtIndexIsNotVisible = true,
        )
    }
}

@Stable
class SketchesGroupingByMonthMediaFilesGridSpec {

    var dateItemSize: IntSize
        get() = IntSize(dateItemSizeState.longValue)
        set(value) {
            dateItemSizeState.invalidateAndSet(value.packedValue)
        }

    var fileItemSize: IntSize
        get() = IntSize(fileItemSizeState.longValue)
        set(value) {
            fileItemSizeState.invalidateAndSet(value.packedValue)
        }

    /**
     * LazyGrid slot sizes may differ by one pixel when using
     * either [androidx.compose.foundation.lazy.grid.GridCells.Fixed]
     * or [androidx.compose.foundation.lazy.grid.GridCells.Adaptive],
     * we only need the larger ones to the compute scroll distance along the main axis.
     *
     * See [androidx.compose.foundation.lazy.grid.calculateCellsCrossAxisSizeImpl].
     */
    private fun MutableLongState.invalidateAndSet(newValue: Long) {
        val oldValue = longValue
        val d1 = unpackInt1(newValue) - unpackInt1(oldValue)
        val d2 = unpackInt2(newValue) - unpackInt2(oldValue)
        if ((d1 != 0 && d1 != -1) || (d2 != 0 && d2 != -1)) {
            longValue = newValue
        }
    }

    private val dateItemSizeState: MutableLongState = mutableLongStateOf(IntSize.Zero.packedValue)
    private val fileItemSizeState: MutableLongState = mutableLongStateOf(IntSize.Zero.packedValue)

    fun getConfig(): SketchesGroupingByMonthMediaFilesGridSpecConfig =
        SketchesGroupingByMonthMediaFilesGridSpecConfig(
            dateItemSizePacked = dateItemSizeState.longValue,
            fileItemSizePacked = fileItemSizeState.longValue,
        )

    fun setConfig(config: SketchesGroupingByMonthMediaFilesGridSpecConfig) {
        dateItemSizeState.longValue = config.dateItemSizePacked
        fileItemSizeState.longValue = config.fileItemSizePacked
    }
}

@Immutable
@Parcelize
data class SketchesGroupingByMonthMediaFilesGridSpecConfig(
    val dateItemSizePacked: Long,
    val fileItemSizePacked: Long,
): Parcelable

private object SketchesGroupingByMonthMediaFilesGridSpecSaver:
    Saver<SketchesGroupingByMonthMediaFilesGridSpec, SketchesGroupingByMonthMediaFilesGridSpecConfig> {

    override fun SaverScope.save(
        value: SketchesGroupingByMonthMediaFilesGridSpec,
    ): SketchesGroupingByMonthMediaFilesGridSpecConfig =
        value.getConfig()

    override fun restore(
        value: SketchesGroupingByMonthMediaFilesGridSpecConfig,
    ): SketchesGroupingByMonthMediaFilesGridSpec =
        SketchesGroupingByMonthMediaFilesGridSpec().apply { setConfig(value) }
}

private inline fun <T: Any> startSelection(
    selection: SnapshotStateSet<T>,
    selectable: T,
    onAlreadyStarted: () -> Unit = { },
) {
    contract {
        callsInPlace(onAlreadyStarted, InvocationKind.AT_MOST_ONCE)
    }
    if (selection.isEmpty()) {
        selection.add(selectable)
    } else {
        onAlreadyStarted()
    }
}

private inline fun <T: Any> processSelection(
    selection: SnapshotStateSet<T>,
    selectable: T,
    onNothingSelected: () -> Unit = { },
) {
    contract {
        callsInPlace(onNothingSelected, InvocationKind.AT_MOST_ONCE)
    }
    if (selection.isNotEmpty()) {
        if (selection.contains(selectable)) {
            selection.remove(selectable)
        } else {
            selection.add(selectable)
        }
    } else {
        onNothingSelected()
    }
}
