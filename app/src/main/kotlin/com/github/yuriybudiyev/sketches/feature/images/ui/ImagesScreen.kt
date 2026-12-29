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

package com.github.yuriybudiyev.sketches.feature.images.ui

import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlinx.coroutines.launch
import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.yuriybudiyev.sketches.R
import com.github.yuriybudiyev.sketches.core.data.model.MediaFile
import com.github.yuriybudiyev.sketches.core.navigation.LocalRootNavMenuController
import com.github.yuriybudiyev.sketches.core.navigation.NavResultHandler
import com.github.yuriybudiyev.sketches.core.platform.content.launchDeleteMediaRequestOrThrow
import com.github.yuriybudiyev.sketches.core.platform.permissions.media.OnRequestMediaAccess
import com.github.yuriybudiyev.sketches.core.platform.share.LocalShareManager
import com.github.yuriybudiyev.sketches.core.platform.systembars.SystemBarsVisibility
import com.github.yuriybudiyev.sketches.core.saveable.rememberSaveableSnapshotStateSet
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesCenteredMessage
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesDeleteImagesConfirmationDialog
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesErrorMessage
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesLoadingIndicator
import com.github.yuriybudiyev.sketches.core.ui.components.appbar.SketchesTopAppBar
import com.github.yuriybudiyev.sketches.core.ui.components.appbar.actions.SelectAction
import com.github.yuriybudiyev.sketches.core.ui.components.appbar.actions.ShareAction
import com.github.yuriybudiyev.sketches.core.ui.components.appbar.actions.SimpleAction
import com.github.yuriybudiyev.sketches.core.ui.components.media.SketchesGroupingByMonthMediaFilesGrid
import com.github.yuriybudiyev.sketches.core.ui.components.media.SketchesMediaGridItemContentType
import com.github.yuriybudiyev.sketches.core.ui.components.media.batch.BatchAction
import com.github.yuriybudiyev.sketches.core.ui.components.media.batch.MediaBatchHandler
import com.github.yuriybudiyev.sketches.core.ui.components.media.batch.rememberMediaBatchState
import com.github.yuriybudiyev.sketches.core.ui.components.media.batch.toMediaDescriptorList
import com.github.yuriybudiyev.sketches.core.ui.components.media.batch.toUriList
import com.github.yuriybudiyev.sketches.core.ui.components.media.calculateMediaIndexWithMonthGroups
import com.github.yuriybudiyev.sketches.core.ui.components.media.fastAnimateScrollToStart
import com.github.yuriybudiyev.sketches.core.ui.components.media.rememberSketchesGroupingByMonthMediaFilesGridSpec
import com.github.yuriybudiyev.sketches.core.ui.graphics.solidColorBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.verticalGradientBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency
import com.github.yuriybudiyev.sketches.core.ui.utils.rememberLastScrollDirectionScrollConnection
import com.github.yuriybudiyev.sketches.core.ui.utils.scrollToItem
import com.github.yuriybudiyev.sketches.feature.image.navigation.ImageScreenNavResult
import com.github.yuriybudiyev.sketches.feature.images.navigation.ImagesNavRoute

@Composable
fun ImagesRoute(
    viewModel: ImagesScreenViewModel,
    onImageClick: (index: Int, file: MediaFile) -> Unit,
    onRequestMediaAccess: OnRequestMediaAccess,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.updateMediaAccess()
    }
    ImagesScreen(
        uiState = uiState,
        onRequestMediaAccess = onRequestMediaAccess,
        onImageClick = onImageClick,
        onDeleteMedia = { files ->
            viewModel.deleteMedia(files)
        },
    )
}

@Composable
fun ImagesScreen(
    uiState: ImagesScreenViewModel.UiState,
    onRequestMediaAccess: OnRequestMediaAccess,
    onImageClick: (index: Int, file: MediaFile) -> Unit,
    onDeleteMedia: (files: Collection<Uri>) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val shareManager by rememberUpdatedState(LocalShareManager.current)
    val onDeleteMedia by rememberUpdatedState(onDeleteMedia)
    var allFiles by remember { mutableStateOf<List<MediaFile>>(emptyList()) }
    val selectedFiles = rememberSaveableSnapshotStateSet<Long>()
    var deleteDialogVisible by rememberSaveable { mutableStateOf(false) }
    val mediaGridState = rememberLazyGridState()
    val mediaGridSpec = rememberSketchesGroupingByMonthMediaFilesGridSpec()
    val mediaGridScrollConnection = rememberLastScrollDirectionScrollConnection(mediaGridState)
    val mediaBatchState = rememberMediaBatchState()
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { (resultCode) ->
            coroutineScope.launch {
                if (resultCode == Activity.RESULT_OK) {
                    selectedFiles.removeAll(mediaBatchState.currentBatch)
                    mediaBatchState.proceed()
                } else {
                    mediaBatchState.reset()
                }
            }
        },
    )
    MediaBatchHandler(
        state = mediaBatchState,
        onShare = { uris, mimeType, chooserTitle ->
            shareManager.startChooserActivity(
                uris = uris,
                mimeType = mimeType,
                chooserTitle = chooserTitle,
                listenerAction = ShareAction,
            )
        },
        onDelete = { uris ->
            deleteRequestLauncher.launchDeleteMediaRequestOrThrow(context, uris)
        },
        onFinish = {
            selectedFiles.clear()
        },
    )
    LaunchedEffect(Unit) {
        snapshotFlow { selectedFiles.isEmpty() }.collect { empty ->
            if (empty) {
                coroutineScope.launch {
                    mediaBatchState.reset()
                }
            }
        }
    }
    DisposableEffect(shareManager) {
        shareManager.registerOnSharedListener(ShareAction) {
            coroutineScope.launch {
                selectedFiles.removeAll(mediaBatchState.currentBatch)
                mediaBatchState.reset()
                if (selectedFiles.isNotEmpty()) {
                    mediaGridState.scrollToItem(
                        files = allFiles,
                        snapToClosestEdge = false,
                    ) { _, file ->
                        selectedFiles.contains(file.id)
                    }
                }
            }
        }
        onDispose {
            shareManager.unregisterOnSharedListener(ShareAction)
        }
    }
    LaunchedEffect(Unit) {
        if (selectedFiles.isEmpty()) {
            deleteDialogVisible = false
        }
    }
    BackHandler(selectedFiles.isNotEmpty()) {
        coroutineScope.launch {
            selectedFiles.clear()
        }
    }
    NavResultHandler<ImageScreenNavResult> { result ->
        mediaGridState.scrollToItem(
            files = allFiles,
            snapToClosestEdge = true,
        ) { index, _ ->
            index == result.fileIndex
        }
    }
    SystemBarsVisibility(visible = true)
    val rootNavMenuController = LocalRootNavMenuController.current
    LaunchedEffect(rootNavMenuController) {
        snapshotFlow { selectedFiles.toSet().isNotEmpty() }.collect { hasSelectedFiles ->
            if (hasSelectedFiles) {
                rootNavMenuController.hideNavMenu()
            } else {
                rootNavMenuController.showNavMenu()
            }
        }
    }
    DisposableEffect(rootNavMenuController) {
        rootNavMenuController.setOnClickListener(ImagesNavRoute) {
            coroutineScope.launch {
                if (allFiles.isNotEmpty()) {
                    mediaGridScrollConnection.reset()
                    mediaGridState.fastAnimateScrollToStart(
                        spec = mediaGridSpec,
                        files = allFiles,
                    )
                }
            }
        }
        onDispose {
            rootNavMenuController.clearOnClickListener(ImagesNavRoute)
        }
    }
    val appBarVisible by remember {
        computedStateOf {
            !mediaGridState.canScrollForward && !mediaGridState.canScrollBackward ||
                mediaGridScrollConnection.neverScrolled ||
                mediaGridScrollConnection.lastScrolledBackward ||
                selectedFiles.isNotEmpty()
        }
    }
    val inSelectionMode by remember { computedStateOf { selectedFiles.isNotEmpty() } }
    val allFilesSelected by remember { computedStateOf { selectedFiles.size >= allFiles.size } }
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .solidColorBackground(colorScheme.background),
    ) {
        when (uiState) {
            is ImagesScreenViewModel.UiState.Empty -> {
                SketchesCenteredMessage(
                    text = stringResource(R.string.no_images_found),
                    modifier = Modifier.matchParentSize(),
                )
                LaunchedEffect(Unit) {
                    mediaGridScrollConnection.reset()
                    if (selectedFiles.isNotEmpty()) {
                        selectedFiles.clear()
                    }
                    if (allFiles.isNotEmpty()) {
                        allFiles = emptyList()
                    }
                }
            }
            is ImagesScreenViewModel.UiState.Loading -> {
                SketchesLoadingIndicator(modifier = Modifier.matchParentSize())
            }
            is ImagesScreenViewModel.UiState.Images -> {
                allFiles = uiState.files
                SketchesGroupingByMonthMediaFilesGrid(
                    files = uiState.files,
                    selectedFiles = selectedFiles,
                    onItemClick = onImageClick,
                    modifier = Modifier
                        .matchParentSize()
                        .nestedScroll(mediaGridScrollConnection),
                    state = mediaGridState,
                    spec = mediaGridSpec,
                    overlayTop = true,
                    overlayBottom = true,
                )
            }
            is ImagesScreenViewModel.UiState.Error -> {
                SketchesErrorMessage(
                    thrown = uiState.thrown,
                    modifier = Modifier.matchParentSize(),
                )
                LaunchedEffect(Unit) {
                    mediaGridScrollConnection.reset()
                    if (selectedFiles.isNotEmpty()) {
                        selectedFiles.clear()
                    }
                    if (allFiles.isNotEmpty()) {
                        allFiles = emptyList()
                    }
                }
            }
        }
        SketchesTopAppBar(
            text = if (selectedFiles.isNotEmpty()) {
                stringResource(
                    R.string.selected_count,
                    selectedFiles.size,
                )
            } else {
                stringResource(ImagesNavRoute.titleRes)
            },
            visible = appBarVisible,
        ) {
            if (onRequestMediaAccess.isEnabled) {
                SimpleAction(
                    iconRes = R.drawable.ic_media_permission,
                    hintRes = R.string.request_media_access,
                    onClick = {
                        onRequestMediaAccess()
                    },
                )
            }
            if (inSelectionMode) {
                SelectAction(
                    selected = allFilesSelected,
                    onSelectAll = {
                        coroutineScope.launch {
                            selectedFiles.addAll(allFiles.map { file -> file.id })
                        }
                    },
                    onSelectNone = {
                        coroutineScope.launch {
                            selectedFiles.clear()
                        }
                    },
                )
                SimpleAction(
                    iconRes = R.drawable.ic_delete,
                    hintRes = R.string.delete_selected,
                    onClick = {
                        deleteDialogVisible = true
                    },
                )
                ShareAction(
                    allFiles = allFiles,
                    selectedFiles = selectedFiles,
                    mediaBatchState = mediaBatchState,
                    coroutineScope = coroutineScope,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                .verticalGradientBackground(
                    topColor = colorScheme.background.withLowTransparency(),
                    bottomColor = colorScheme.background,
                ),
        )
        if (deleteDialogVisible) {
            SketchesDeleteImagesConfirmationDialog(
                count = selectedFiles.size,
                onDelete = {
                    deleteDialogVisible = false
                    coroutineScope.launch {
                        val snapshot = selectedFiles.toSet()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            mediaBatchState.start(
                                media = allFiles.toMediaDescriptorList(snapshot),
                                payload = BatchAction.Delete,
                            )
                        } else {
                            selectedFiles.clear()
                            onDeleteMedia(allFiles.toUriList(snapshot))
                        }
                    }
                },
                onDismiss = {
                    deleteDialogVisible = false
                },
            )
        }
    }
}

private suspend inline fun LazyGridState.scrollToItem(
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
    val itemIndex = calculateMediaIndexWithMonthGroups(
        files = files,
        predicate = predicate,
    )
    if (itemIndex != -1) {
        scrollToItem(
            index = itemIndex,
            contentType = SketchesMediaGridItemContentType.File,
            snapToClosestEdge = snapToClosestEdge,
            onlyIfItemAtIndexIsNotVisible = true,
        )
    }
}

private const val ShareAction: String =
    "com.github.yuriybudiyev.sketches.feature.images.ui.ShareAction"
