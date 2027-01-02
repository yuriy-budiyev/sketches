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

package com.github.yuriybudiyev.sketches.feature.image.ui

import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.ceil
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import android.content.ClipData
import android.os.Build
import android.os.Parcelable
import android.text.format.Formatter.formatFileSize
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.yuriybudiyev.sketches.R
import com.github.yuriybudiyev.sketches.core.data.model.MediaData
import com.github.yuriybudiyev.sketches.core.data.model.MediaFile
import com.github.yuriybudiyev.sketches.core.data.model.MediaType
import com.github.yuriybudiyev.sketches.core.navigation.LocalNavResultStore
import com.github.yuriybudiyev.sketches.core.platform.content.launchDeleteMediaRequest
import com.github.yuriybudiyev.sketches.core.platform.share.LocalShareManager
import com.github.yuriybudiyev.sketches.core.platform.systembars.LocalSystemBarsController
import com.github.yuriybudiyev.sketches.core.text.capitalizeFirstChar
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultAnimateItem
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesActionButton
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesDeleteBookmarksConfirmationDialog
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesDeleteImagesConfirmationDialog
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesErrorMessage
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesLoadingIndicator
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesZoomableBoxState
import com.github.yuriybudiyev.sketches.core.ui.components.appbar.SketchesAppBar
import com.github.yuriybudiyev.sketches.core.ui.components.appbar.actions.SimpleAction
import com.github.yuriybudiyev.sketches.core.ui.components.media.SketchesPreviewAsyncImage
import com.github.yuriybudiyev.sketches.core.ui.components.media.SketchesThumbnailAsyncImage
import com.github.yuriybudiyev.sketches.core.ui.components.media.player.SketchesMediaPlayer
import com.github.yuriybudiyev.sketches.core.ui.components.media.player.rememberSketchesMediaState
import com.github.yuriybudiyev.sketches.core.ui.components.rememberSketchesZoomableBoxState
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.solidColorBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.verticalGradientBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.withHighTransparency
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency
import com.github.yuriybudiyev.sketches.core.ui.utils.DefaultLazyLayoutCacheWindow
import com.github.yuriybudiyev.sketches.core.ui.utils.fastAnimateScrollToItemCentered
import com.github.yuriybudiyev.sketches.core.ui.utils.rememberUpdatedIntState
import com.github.yuriybudiyev.sketches.core.ui.utils.scrollToItemCentered
import com.github.yuriybudiyev.sketches.feature.image.navigation.ImageScreenNavResult

@Composable
fun ImageRoute(viewModel: ImageScreenViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.updateMediaAccess()
    }
    val navResultStore = LocalNavResultStore.current
    ImageScreen(
        uiState = uiState,
        onChange = { index, file ->
            val fileId = file.id
            viewModel.setCurrentFileInfo(
                fileIndex = index,
                fileId = fileId,
            )
            navResultStore.putNavResult(
                ImageScreenNavResult(
                    fileIndex = index,
                    fileId = fileId,
                ),
            )
        },
        onDeleteImage = { _, file ->
            viewModel.deleteMedia(listOf(file.data.uri.toUri()))
        },
        onCreateBookmark = { mediaId ->
            viewModel.createBookmark(mediaId)
        },
        onDeleteBookmark = { mediaId ->
            viewModel.deleteBookmark(mediaId)
        },
    )
}

@Composable
fun ImageScreen(
    uiState: ImageScreenViewModel.UiState,
    onChange: (index: Int, file: MediaFile) -> Unit,
    onDeleteImage: (index: Int, file: MediaFile) -> Unit,
    onCreateBookmark: (mediaId: Long) -> Unit,
    onDeleteBookmark: (mediaId: Long) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .solidColorBackground(MaterialTheme.colorScheme.background),
    ) {
        when (uiState) {
            is ImageScreenViewModel.UiState.Empty -> {
                val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
                SideEffect(onBackPressedDispatcherOwner) {
                    onBackPressedDispatcherOwner?.onBackPressedDispatcher?.onBackPressed()
                }
            }
            is ImageScreenViewModel.UiState.Loading -> {
                SketchesLoadingIndicator(modifier = Modifier.matchParentSize())
            }
            is ImageScreenViewModel.UiState.Image -> {
                ImageScreenLayout(
                    index = uiState.index,
                    files = uiState.files,
                    onChange = onChange,
                    onDeleteImage = onDeleteImage,
                    onCreateBookmark = onCreateBookmark,
                    onDeleteBookmark = onDeleteBookmark,
                    modifier = Modifier.matchParentSize(),
                )
            }
            is ImageScreenViewModel.UiState.Error -> {
                SketchesErrorMessage(
                    thrown = uiState.thrown,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ImageScreenLayout(
    index: Int,
    files: List<MediaFile>,
    onChange: (index: Int, file: MediaFile) -> Unit,
    onDeleteImage: (index: Int, file: MediaFile) -> Unit,
    onCreateBookmark: (mediaId: Long) -> Unit,
    onDeleteBookmark: (mediaId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentIndex by rememberSaveable { mutableIntStateOf(index) }.apply {
        val maxIndex = files.size - 1
        if (intValue > maxIndex) {
            intValue = maxIndex
        }
    }
    val files by rememberUpdatedState(files)
    val currentFile by remember { computedStateOf { files[currentIndex] } }
    val hasBookmark by remember { computedStateOf { currentFile.bookmark != null } }
    val context = LocalContext.current
    val shareManager by rememberUpdatedState(LocalShareManager.current)
    val onChange by rememberUpdatedState(onChange)
    val onDeleteImage by rememberUpdatedState(onDeleteImage)
    val onCreateBookmark by rememberUpdatedState(onCreateBookmark)
    val onDeleteBookmark by rememberUpdatedState(onDeleteBookmark)
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(currentIndex) { files.size }
    val barState = rememberLazyListState(currentIndex)
    val infoBottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var infoBottomSheetVisible by rememberSaveable { mutableStateOf(false) }
    val systemBarsController by rememberUpdatedState(LocalSystemBarsController.current)
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { },
    )
    var deleteImageDialogVisible by rememberSaveable { mutableStateOf(false) }
    var deleteBookmarkDialogVisible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(index) {
        pagerState.scrollToPage(index)
    }
    LaunchedEffect(Unit) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            currentIndex = page
            onChange(
                page,
                files[page],
            )
            coroutineScope.launch {
                barState.fastAnimateScrollToItemCentered(page)
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { systemBarsController.isSystemBarsVisible }.collect { visible ->
            if (visible) {
                coroutineScope.launch {
                    barState.scrollToItemCentered(pagerState.currentPage)
                }
            }
        }
    }
    val colorScheme = MaterialTheme.colorScheme
    val dimens = LocalDimens.current
    val layoutDirection = LocalLayoutDirection.current
    val navBarInsets = WindowInsets.navigationBars
    val navBarPaddings = navBarInsets.asPaddingValues()
    val navBarPaddingStart = navBarPaddings.calculateStartPadding(layoutDirection)
    val navBarPaddingEnd = navBarPaddings.calculateEndPadding(layoutDirection)
    val windowInsetsIgnoringVisibility = systemBarsController.insets
    val contentInsets = windowInsetsIgnoringVisibility.navigationBars
        .union(windowInsetsIgnoringVisibility.captionBar.only(WindowInsetsSides.Top))
        .union(windowInsetsIgnoringVisibility.statusBars.only(WindowInsetsSides.Top))
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    val contentPaddings = contentInsets.asPaddingValues()
    val contentPaddingStartVisible = contentPaddings.calculateStartPadding(layoutDirection)
    val contentPaddingTopVisible = contentPaddings.calculateTopPadding()
    val contentPaddingEndVisible = contentPaddings.calculateEndPadding(layoutDirection)
    val contentPaddingBottomVisible = contentPaddings.calculateBottomPadding()
    var uiVisible by remember { mutableStateOf(true) }
    val contentPaddingStart by animateDpAsState(
        targetValue = if (uiVisible) {
            contentPaddingStartVisible
        } else {
            0.dp
        },
        animationSpec = defaultAnimationSpec(),
    )
    val contentPaddingEnd by animateDpAsState(
        targetValue = if (uiVisible) {
            contentPaddingEndVisible
        } else {
            0.dp
        },
        animationSpec = defaultAnimationSpec(),
    )
    val contentPaddingBottom by animateDpAsState(
        targetValue = if (uiVisible) {
            contentPaddingBottomVisible
        } else {
            0.dp
        },
        animationSpec = defaultAnimationSpec(),
    )
    val controllerPaddingBottom by animateDpAsState(
        targetValue = if (uiVisible) {
            dimens.mediaBarHeight
        } else {
            0.dp
        },
        animationSpec = defaultAnimationSpec(),
    )
    val uiAlpha by animateFloatAsState(
        targetValue = if (uiVisible) 1F else 0F,
        animationSpec = defaultAnimationSpec(),
    )
    val mediaBarHeight = dimens.mediaBarHeight + contentPaddingBottomVisible
    val mediaBarTranslation by animateFloatAsState(
        targetValue = if (uiVisible) {
            0F
        } else {
            with(LocalDensity.current) {
                mediaBarHeight.toPx()
            }
        },
        animationSpec = defaultAnimationSpec(),
    )
    val topAppBarHeight = contentPaddingTopVisible + dimens.material3AppBarHeight
    val topAppBarTranslation by animateFloatAsState(
        targetValue = if (uiVisible) {
            0F
        } else {
            with(LocalDensity.current) {
                -topAppBarHeight.toPx()
            }
        },
        animationSpec = defaultAnimationSpec(),
    )
    val uiInComposition by remember { computedStateOf { uiVisible || uiAlpha > 0F } }
    Box(modifier = modifier) {
        MediaPager(
            state = pagerState,
            files = files,
            onPageTap = {
                coroutineScope.launch {
                    if (uiVisible) {
                        systemBarsController.hideSystemBars()
                        uiVisible = false
                    } else {
                        systemBarsController.showSystemBars()
                        uiVisible = true
                    }
                }
            },
            controllerVisible = uiVisible,
            controllerStartPadding = if (navBarPaddingStart > 0.dp) contentPaddingStart else 0.dp,
            controllerEndPadding = if (navBarPaddingEnd > 0.dp) contentPaddingEnd else 0.dp,
            controlsStartPadding =
                if (navBarPaddingStart == 0.dp) {
                    contentPaddingStartVisible
                } else {
                    contentPaddingStartVisible - contentPaddingStart
                },
            controlsEndPadding =
                if (navBarPaddingEnd == 0.dp) {
                    contentPaddingEndVisible
                } else {
                    contentPaddingEndVisible - contentPaddingEnd
                },
            controllerBottomPadding = contentPaddingBottom + controllerPaddingBottom,
            modifier = Modifier.matchParentSize(),
        )
        if (uiInComposition) {
            if (contentPaddingStart > 0.dp && navBarPaddingStart > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxHeight()
                        .width(contentPaddingStart)
                        .drawBehind {
                            val top = topAppBarHeight.toPx() + topAppBarTranslation
                            val height =
                                size.height - top - mediaBarHeight.toPx() + mediaBarTranslation
                            drawRect(
                                color = colorScheme.background.withLowTransparency(),
                                alpha = uiAlpha,
                                topLeft = Offset(x = 0F, y = ceil(top)),
                                size = Size(width = size.width, height = ceil(height)),
                            )
                        },
                )
            }
            if (contentPaddingEnd > 0.dp && navBarPaddingEnd > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .fillMaxHeight()
                        .width(contentPaddingEnd)
                        .drawBehind {
                            val top = topAppBarHeight.toPx() + topAppBarTranslation
                            val height =
                                size.height - top - mediaBarHeight.toPx() + mediaBarTranslation
                            drawRect(
                                color = colorScheme.background.withLowTransparency(),
                                alpha = uiAlpha,
                                topLeft = Offset(x = 0F, y = ceil(top)),
                                size = Size(width = size.width, height = ceil(height)),
                            )
                        },
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .graphicsLayer {
                        alpha = uiAlpha
                        translationY = ceil(mediaBarTranslation)
                    }
                    .fillMaxWidth()
                    .height(mediaBarHeight)
                    .run {
                        if (contentPaddingBottomVisible > 0.dp) {
                            verticalGradientBackground(
                                topColor = colorScheme.background.withLowTransparency(),
                                bottomColor = colorScheme.background,
                                start = with(LocalDensity.current) {
                                    (dimens.mediaBarHeight.toPx() / mediaBarHeight.toPx()).coerceIn(0F, 1F)
                                },
                            )
                        } else {
                            solidColorBackground(colorScheme.background.withLowTransparency())
                        }
                    },
            )
            MediaBar(
                currentIndex = currentIndex,
                state = barState,
                files = files,
                onItemClick = { index, _ ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = index,
                            animationSpec = defaultAnimationSpec(),
                        )
                    }
                },
                contentPaddingStart = contentPaddingStartVisible,
                contentPaddingEnd = contentPaddingEndVisible,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = contentPaddingBottom)
                    .graphicsLayer {
                        alpha = uiAlpha
                        translationY = ceil(mediaBarTranslation)
                    }
                    .height(dimens.mediaBarHeight)
                    .fillMaxWidth(),
            )
            val appBarHeight = dimens.material3AppBarHeight + contentPaddingTopVisible
            SketchesAppBar(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = uiAlpha
                        translationY = ceil(topAppBarTranslation)
                    }
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(appBarHeight)
                    .run {
                        if (contentPaddingTopVisible > 0.dp) {
                            verticalGradientBackground(
                                colorScheme.background,
                                colorScheme.background.withLowTransparency(),
                                end = with(LocalDensity.current) {
                                    contentPaddingTopVisible.toPx() / appBarHeight.toPx()
                                },
                            )
                        } else {
                            solidColorBackground(colorScheme.background.withLowTransparency())
                        }
                    }
                    .padding(
                        top = contentPaddingTopVisible,
                        start = contentPaddingStartVisible,
                        end = contentPaddingEndVisible,
                    ),
                backButtonEnabled = true,
            ) {
                SimpleAction(
                    iconRes = R.drawable.ic_show_info,
                    hintRes = R.string.show_info,
                    onClick = {
                        infoBottomSheetVisible = true
                    },
                )
                SimpleAction(
                    iconRes = if (hasBookmark) {
                        R.drawable.ic_bookmark_delete
                    } else {
                        R.drawable.ic_bookmark_create
                    },
                    hintRes = if (hasBookmark) {
                        R.string.delete_bookmark
                    } else {
                        R.string.create_bookmark
                    },
                    onClick = {
                        val file = currentFile
                        if (file.bookmark != null) {
                            deleteBookmarkDialogVisible = true
                        } else {
                            onCreateBookmark(file.id)
                        }
                    },
                )
                SimpleAction(
                    iconRes = R.drawable.ic_delete,
                    hintRes = R.string.delete_image,
                    onClick = {
                        deleteImageDialogVisible = true
                    },
                )
                val shareHint by rememberUpdatedState(stringResource(R.string.share_image))
                SketchesActionButton(
                    icon = painterResource(R.drawable.ic_share),
                    hint = shareHint,
                    onClick = {
                        coroutineScope.launch {
                            val file = currentFile
                            shareManager.startChooserActivity(
                                file.data.uri.toUri(),
                                file.mimeType,
                                shareHint,
                            )
                        }
                    },
                )
            }
        }
        if (deleteImageDialogVisible) {
            SketchesDeleteImagesConfirmationDialog(
                count = 1,
                onDelete = {
                    deleteImageDialogVisible = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        coroutineScope.launch {
                            deleteRequestLauncher.launchDeleteMediaRequest(
                                context,
                                listOf(currentFile.data.uri.toUri()),
                            )
                        }
                    } else {
                        onDeleteImage(
                            currentIndex,
                            currentFile,
                        )
                    }
                },
                onDismiss = {
                    deleteImageDialogVisible = false
                },
            )
        }
        if (deleteBookmarkDialogVisible) {
            SketchesDeleteBookmarksConfirmationDialog(
                count = 1,
                onDelete = {
                    deleteBookmarkDialogVisible = false
                    onDeleteBookmark(currentFile.id)
                },
                onDismiss = {
                    deleteBookmarkDialogVisible = false
                },
            )
        }
        if (infoBottomSheetVisible) {
            MediaInfoBottomSheet(
                file = currentFile,
                state = infoBottomSheetState,
                onDismissRequest = {
                    infoBottomSheetVisible = false
                },
            )
        }
    }
}

@Composable
@ExperimentalMaterial3Api
private fun MediaInfoBottomSheet(
    file: MediaFile,
    state: SheetState,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current
    val dateFormatter = remember(locale) {
        DateTimeFormatter
            .ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT)
            .withLocale(locale.platformLocale)
    }
    val scrollState = rememberScrollState()
    ModalBottomSheet(
        sheetState = state,
        dragHandle = null,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    top = 24.dp,
                    end = 20.dp,
                    bottom = 8.dp,
                ),
        ) {
            Text(
                text = stringResource(R.string.media_info_title),
                fontSize = 22.sp,
                lineHeight = 28.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 4.dp,
                        top = 0.dp,
                        end = 4.dp,
                        bottom = 2.dp,
                    ),
            )
            MediaInfoBottomSheetField(
                name = stringResource(R.string.media_info_field_name),
                value = file.name,
            )
            val path = file.path
            if (path != null) {
                MediaInfoBottomSheetField(
                    name = stringResource(R.string.media_info_field_path),
                    value = path,
                )
            }
            MediaInfoBottomSheetField(
                name = stringResource(R.string.media_info_field_date_added),
                value = dateFormatter.format(file.dateAdded).capitalizeFirstChar(),
            )
            val dateTaken = file.dateTaken
            if (dateTaken != null) {
                MediaInfoBottomSheetField(
                    name = stringResource(R.string.media_info_field_date_taken),
                    value = dateFormatter.format(dateTaken).capitalizeFirstChar(),
                )
            }
            val duration = file.duration
            if (duration != null && duration.isPositive) {
                val seconds = duration.seconds
                MediaInfoBottomSheetField(
                    name = stringResource(R.string.media_info_field_duration),
                    value = String.format(
                        LocalLocale.current.platformLocale,
                        "%02d:%02d:%02d",
                        seconds / 3600,
                        seconds % 3600 / 60,
                        seconds % 60,
                    ),
                )
            }
            val width = file.width
            val height = file.height
            if (width > 0 && height > 0) {
                MediaInfoBottomSheetField(
                    name = stringResource(R.string.media_info_field_width),
                    value = width.toString(),
                )
                MediaInfoBottomSheetField(
                    name = stringResource(R.string.media_info_field_height),
                    value = height.toString(),
                )
            }
            val size = file.size
            if (size > 0L) {
                MediaInfoBottomSheetField(
                    name = stringResource(R.string.media_info_field_size),
                    value = formatFileSize(context, size),
                )
            }
            MediaInfoBottomSheetField(
                name = stringResource(R.string.media_info_field_mime_type),
                value = file.mimeType,
            )
        }
    }
}

@Composable
private fun MediaInfoBottomSheetField(
    name: String,
    value: String,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable {
                coroutineScope.launch {
                    clipboard.setClipEntry(ClipData.newPlainText(name, value).toClipEntry())
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .padding(
                start = 4.dp,
                top = 2.dp,
                end = 4.dp,
                bottom = 2.dp,
            ),
    ) {
        Text(
            text = name,
            fontSize = 16.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = value,
            fontSize = 16.sp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MediaPager(
    state: PagerState,
    files: List<MediaFile>,
    onPageTap: () -> Unit,
    controllerVisible: Boolean,
    controllerStartPadding: Dp,
    controllerEndPadding: Dp,
    controllerBottomPadding: Dp,
    controlsStartPadding: Dp,
    controlsEndPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val files by rememberUpdatedState(files)
    val onPageTap by rememberUpdatedState(onPageTap)
    val controllerVisible by rememberUpdatedState(controllerVisible)
    val controllerStartPadding by rememberUpdatedState(controllerStartPadding)
    val controllerEndPadding by rememberUpdatedState(controllerEndPadding)
    val controllerBottomPadding by rememberUpdatedState(controllerBottomPadding)
    val controlsStartPadding by rememberUpdatedState(controlsStartPadding)
    val controlsEndPadding by rememberUpdatedState(controlsEndPadding)
    HorizontalPager(
        state = state,
        key = { page -> files[page].id },
        beyondViewportPageCount = 0,
        flingBehavior = PagerDefaults.flingBehavior(
            state = state,
            snapAnimationSpec = defaultAnimationSpec(),
        ),
        modifier = modifier,
    ) { page ->
        val file = files[page]
        MediaPage(
            state = state,
            number = page,
            fileData = file.data,
            fileType = file.mediaType,
            onPageTap = onPageTap,
            controllerVisible = controllerVisible,
            controllerStartPadding = controllerStartPadding,
            controllerEndPadding = controllerEndPadding,
            controllerBottomPadding = controllerBottomPadding,
            controlsStartPadding = controlsStartPadding,
            controlsEndPadding = controlsEndPadding,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MediaPage(
    state: PagerState,
    number: Int,
    fileData: MediaData,
    fileType: MediaType,
    onPageTap: () -> Unit,
    controllerVisible: Boolean,
    controllerStartPadding: Dp,
    controllerEndPadding: Dp,
    controllerBottomPadding: Dp,
    controlsStartPadding: Dp,
    controlsEndPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val number by rememberUpdatedIntState(number)
    val zoomableState = rememberSketchesZoomableBoxState()
    LaunchedEffect(
        state,
        zoomableState,
    ) {
        snapshotFlow { state.currentPage }.collect { currentPage ->
            if (currentPage != number) {
                zoomableState.unzoom(animate = false)
            }
        }
    }
    BackHandler(zoomableState.isZoomed) {
        zoomableState.unzoom(animate = true)
    }
    when (fileType) {
        MediaType.Image -> {
            ImagePage(
                state = state,
                zoomableState = zoomableState,
                number = number,
                fileData = fileData,
                onPageTap = onPageTap,
                modifier = modifier,
            )
        }
        MediaType.Video -> {
            VideoPage(
                state = state,
                zoomableState = zoomableState,
                number = number,
                fileData = fileData,
                onPageTap = onPageTap,
                controllerVisible = controllerVisible,
                controllerStartPadding = controllerStartPadding,
                controllerEndPadding = controllerEndPadding,
                controllerBottomPadding = controllerBottomPadding,
                controlsStartPadding = controlsStartPadding,
                controlsEndPadding = controlsEndPadding,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun ImagePage(
    state: PagerState,
    zoomableState: SketchesZoomableBoxState,
    number: Int,
    fileData: MediaData,
    onPageTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val number by rememberUpdatedIntState(number)
    var displayedPage by remember { mutableStateOf(state.currentPage == number) }
    LaunchedEffect(state) {
        snapshotFlow { state.currentPage }.collect { currentPage ->
            displayedPage = currentPage == number
        }
    }
    SketchesPreviewAsyncImage(
        data = fileData,
        contentDescription = stringResource(R.string.image),
        onTap = onPageTap,
        modifier = modifier,
        zoomableState = zoomableState,
    )
}

@Composable
private fun VideoPage(
    state: PagerState,
    zoomableState: SketchesZoomableBoxState,
    number: Int,
    fileData: MediaData,
    onPageTap: () -> Unit,
    controllerVisible: Boolean,
    controllerStartPadding: Dp,
    controllerEndPadding: Dp,
    controllerBottomPadding: Dp,
    controlsStartPadding: Dp,
    controlsEndPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val number by rememberUpdatedIntState(number)
    val mediaState = rememberSketchesMediaState()
    DisposableEffect(fileData) {
        mediaState.open(fileData)
        onDispose {
            mediaState.close()
            mediaState.release()
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.currentPage }.collect { currentPage ->
            if (currentPage == number) {
                mediaState.coroutineScope.launch {
                    if (mediaState.isVolumeEnabled) {
                        mediaState.disableVolume()
                    }
                    if (!mediaState.isPlaying) {
                        mediaState.playIfNotPlayed()
                    }
                }
            } else {
                mediaState.coroutineScope.launch {
                    if (mediaState.isPlaying) {
                        mediaState.pause()
                    }
                    if (mediaState.isVolumeEnabled) {
                        mediaState.disableVolume()
                    }
                    mediaState.resetNotPlayed()
                }
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        mediaState.coroutineScope.launch {
            mediaState.pause()
        }
    }
    SketchesMediaPlayer(
        state = mediaState,
        onDisplayTap = onPageTap,
        controllerVisible = controllerVisible,
        controllerStartPadding = controllerStartPadding,
        controllerEndPadding = controllerEndPadding,
        controllerBottomPadding = controllerBottomPadding,
        controlsStartPadding = controlsStartPadding,
        controlsEndPadding = controlsEndPadding,
        modifier = modifier,
        zoomableState = zoomableState,
    )
}

@Composable
private fun MediaBar(
    currentIndex: Int,
    state: LazyListState,
    files: List<MediaFile>,
    contentPaddingStart: Dp,
    contentPaddingEnd: Dp,
    onItemClick: (index: Int, file: MediaFile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentIndex by rememberUpdatedIntState(currentIndex)
    val files by rememberUpdatedState(files)
    val onItemClick by rememberUpdatedState(onItemClick)
    val dimens = LocalDimens.current
    LazyRow(
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(
            start = contentPaddingStart,
            end = contentPaddingEnd,
        ),
        horizontalArrangement = Arrangement.spacedBy(
            space = dimens.mediaBarItemSpacing,
            alignment = Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
        cacheWindow = remember { DefaultLazyLayoutCacheWindow() },
    ) {
        items(
            count = files.size,
            key = { position -> MediaBarItemKey(files[position].id) },
            contentType = { MediaBarItemContentType },
        ) { position ->
            val file = files[position]
            MediaBarItem(
                data = file.data,
                mediaType = file.mediaType,
                isCurrentItem = position == currentIndex,
                onClick = { onItemClick(position, file) },
                modifier = Modifier.defaultAnimateItem(),
            )
        }
    }
}

@Composable
private fun MediaBarItem(
    data: MediaData,
    mediaType: MediaType,
    isCurrentItem: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val dimens = LocalDimens.current
    Box(
        modifier = modifier
            .size(size = dimens.mediaBarItemSize)
            .border(
                width = dimens.mediaItemBorderThickness,
                color = if (isCurrentItem) {
                    colorScheme.onBackground.withLowTransparency()
                } else {
                    colorScheme.onBackground.withHighTransparency()
                },
                shape = RectangleShape,
            )
            .clipToBounds()
            .clickable(onClick = onClick),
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
        if (mediaType == MediaType.Video) {
            Icon(
                painter = painterResource(R.drawable.ic_video),
                contentDescription = stringResource(R.string.video),
                tint = colorScheme.onBackground,
                modifier = Modifier
                    .align(alignment = Alignment.BottomStart)
                    .padding(all = dimens.mediaBarVideoIconPadding)
                    .dropShadow(
                        shape = CircleShape,
                        shadow = Shadow(
                            radius = dimens.shadowBlurRadius,
                            color = colorScheme.background.withLowTransparency(),
                        ),
                    ),
            )
        }
    }
}

@Immutable
@Parcelize
private data class MediaBarItemKey(val id: Long): Parcelable

@Immutable
private data object MediaBarItemContentType
