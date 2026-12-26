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

package com.github.yuriybudiyev.sketches.core.ui.components.media.player

import kotlin.math.roundToLong
import kotlinx.coroutines.launch
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.yuriybudiyev.sketches.R
import com.github.yuriybudiyev.sketches.core.ui.animation.DefaultAnimatedVisibility
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.animation.slowAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.components.HintPosition
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesActionButton
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesSlider
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesZoomableBox
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesZoomableBoxState
import com.github.yuriybudiyev.sketches.core.ui.components.media.common.MediaPreviewPlaceholder
import com.github.yuriybudiyev.sketches.core.ui.components.rememberSketchesZoomableBoxState
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.solidColorBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.withHighTransparency
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency

@Composable
fun SketchesMediaPlayer(
    state: SketchesMediaState,
    onDisplayTap: () -> Unit,
    controllerVisible: Boolean,
    modifier: Modifier = Modifier,
    zoomableState: SketchesZoomableBoxState = rememberSketchesZoomableBoxState(),
    controllerStartPadding: Dp = 0.dp,
    controllerEndPadding: Dp = 0.dp,
    controllerBottomPadding: Dp = 0.dp,
    controlsStartPadding: Dp = 0.dp,
    controlsEndPadding: Dp = 0.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    controlsBackgroundColor: Color = backgroundColor.withLowTransparency(),
    controlsColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    Box(modifier = modifier) {
        SketchesMediaDisplay(
            state = state,
            modifier = Modifier.matchParentSize(),
            zoomableState = zoomableState,
            onTap = onDisplayTap,
            backgroundColor = backgroundColor,
            indicatorColor = controlsColor,
        )
        DefaultAnimatedVisibility(
            visible = controllerVisible,
            modifier = Modifier.align(Alignment.BottomStart),
        ) {
            SketchesMediaController(
                state = state,
                modifier = Modifier
                    .padding(
                        start = controllerStartPadding,
                        end = controllerEndPadding,
                        bottom = controllerBottomPadding,
                    )
                    .fillMaxWidth()
                    .height(height = 64.dp)
                    .solidColorBackground(controlsBackgroundColor)
                    .padding(
                        start = controlsStartPadding + 4.dp,
                        end = controlsEndPadding + 4.dp,
                    )
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { /* no-op */ },
                    ),
                color = controlsColor,
            )
        }
    }
}

@Composable
fun SketchesMediaDisplay(
    state: SketchesMediaState,
    modifier: Modifier = Modifier,
    zoomableState: SketchesZoomableBoxState = rememberSketchesZoomableBoxState(),
    onTap: (() -> Unit)? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    indicatorColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    val contentAlpha = remember { Animatable(0F).apply { updateBounds(0F, 1F) } }
    var placeholderVisible by remember { mutableStateOf(true) }
    var errorVisible by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        contentAlpha.snapTo(0F)
        placeholderVisible = true
        errorVisible = false
        snapshotFlow { state.isVideoSizeInitialized to state.isPlaybackError }
            .collect { [sizeInitialized, playbackError] ->
                contentAlpha.snapTo(0F)
                placeholderVisible = true
                if (playbackError) {
                    errorVisible = true
                    contentAlpha.animateTo(1F, defaultAnimationSpec())
                } else if (sizeInitialized) {
                    errorVisible = false
                    contentAlpha.animateTo(1F, slowAnimationSpec())
                    placeholderVisible = false
                }
            }
    }
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .solidColorBackground(backgroundColor),
        )
        if (placeholderVisible) {
            MediaPreviewPlaceholder(
                data = state.data,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        SketchesZoomableBox(
            modifier = Modifier
                .graphicsLayer {
                    alpha = contentAlpha.value
                }
                .matchParentSize(),
            state = zoomableState,
            onTap = onTap,
        ) {
            val displayAspectRatio = state.displayAspectRatio
            AndroidView(
                modifier = Modifier
                    .zoomable()
                    .aspectRatio(
                        ratio = displayAspectRatio,
                        matchHeightConstraintsFirst = displayAspectRatio < 1F,
                    ),
                factory = { context -> TextureView(context) },
                update = { view -> state.setVideoView(view) },
                onReset = { view -> state.clearVideoView(view) },
                onRelease = { view -> state.clearVideoView(view) },
            )
        }
        if (errorVisible) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = contentAlpha.value
                    }
                    .padding(24.dp)
                    .dropShadow(
                        shape = MaterialTheme.shapes.small,
                        shadow = Shadow(
                            radius = LocalDimens.current.errorShadowBlurRadius,
                            color = MaterialTheme.colorScheme.background.withHighTransparency(),
                        ),
                    ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image_error),
                    contentDescription = stringResource(R.string.image_error),
                    tint = indicatorColor,
                )
            }
        }
    }
}

@Composable
fun SketchesMediaController(
    state: SketchesMediaState,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SketchesActionButton(
            icon = painterResource(
                if (state.isPlaying) {
                    R.drawable.ic_pause
                } else {
                    R.drawable.ic_play
                },
            ),
            iconColor = color,
            hint = stringResource(
                id = if (state.isPlaying) {
                    R.string.pause
                } else {
                    R.string.play
                },
            ),
            hintPosition = HintPosition.Above,
            onClick = {
                state.coroutineScope.launch {
                    if (state.isPlaying) {
                        state.pause()
                    } else {
                        state.play()
                    }
                }
            },
        )
        val position = state.position
        val duration = state.duration
        var seeking by remember { mutableStateOf(false) }
        var playingOnSeek by remember { mutableStateOf(false) }
        SketchesSlider(
            value = if (
                position != SketchesMediaState.UnknownTime
                && duration != SketchesMediaState.UnknownTime
            ) {
                (position.toDouble() / duration.toDouble()).toFloat()
            } else {
                0F
            },
            onValueChange = { value ->
                if (!seeking) {
                    seeking = true
                    playingOnSeek = state.isPlaying
                    if (playingOnSeek) {
                        state.coroutineScope.launch {
                            state.pause()
                        }
                    }
                }
                if (duration != SketchesMediaState.UnknownTime) {
                    val newPosition = (duration.toDouble() * value.toDouble()).roundToLong()
                    state.coroutineScope.launch {
                        state.seek(newPosition)
                    }
                }
            },
            onValueChangeFinished = {
                if (playingOnSeek) {
                    playingOnSeek = false
                    if (state.position < state.duration) {
                        state.coroutineScope.launch {
                            state.play()
                        }
                    }
                }
                seeking = false
            },
            modifier = Modifier.weight(weight = 1F),
            thumbColor = color,
            trackColor = color.withLowTransparency(),
        )
        SketchesActionButton(
            icon = painterResource(
                if (state.isVolumeEnabled) {
                    R.drawable.ic_volume_enabled
                } else {
                    R.drawable.ic_volume_disabled
                },
            ),
            iconColor = color,
            hint = stringResource(
                id = if (state.isVolumeEnabled) {
                    R.string.disable_volume
                } else {
                    R.string.enable_volume
                },
            ),
            hintPosition = HintPosition.Above,
            onClick = {
                state.coroutineScope.launch {
                    if (state.isVolumeEnabled) {
                        state.disableVolume()
                    } else {
                        state.enableVolume()
                    }
                }
            },
        )
    }
}
