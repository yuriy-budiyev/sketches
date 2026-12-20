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

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.BitmapImage
import coil3.DrawableImage
import coil3.Image
import coil3.compose.asPainter
import coil3.compose.rememberConstraintsSizeResolver
import coil3.decode.DataSource
import coil3.imageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Scale
import coil3.size.SizeResolver
import com.github.yuriybudiyev.sketches.R
import com.github.yuriybudiyev.sketches.core.data.model.MediaData
import com.github.yuriybudiyev.sketches.core.imageloader.components.cache.allowLocalDiskCache
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.animation.fastAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.animation.slowAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.components.SketchesZoomableBox
import com.github.yuriybudiyev.sketches.core.ui.components.ZoomState
import com.github.yuriybudiyev.sketches.core.ui.components.media.common.MediaPreviewPlaceholder
import com.github.yuriybudiyev.sketches.core.ui.components.rememberZoomState
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.solidColorBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.withHighTransparency
import android.graphics.drawable.Animatable as AndroidAnimatable

@Composable
fun SketchesThumbnailAsyncImage(
    data: MediaData,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val sizeResolver = rememberConstraintsSizeResolver()
    val imageAlpha = remember { Animatable(0F).apply { updateBounds(0F, 1F) } }
    var imagePainter by remember { mutableStateOf<Painter?>(null, referentialEqualityPolicy()) }
    var errorVisible by remember { mutableStateOf(false) }
    LaunchedEffect(data, context, sizeResolver) {
        imageAlpha.snapTo(0F)
        imagePainter = null
        errorVisible = false
        val imageRequest = ImageRequest.Builder(context)
            .data(data)
            .size(sizeResolver)
            .scale(Scale.FILL)
            .allowLocalDiskCache(true)
            .build()
        val imageResult = context.imageLoader.execute(imageRequest)
        when (imageResult) {
            is SuccessResult -> {
                imagePainter = imageResult.image.asPainter(context, FilterQuality.High)
                if (imageResult.dataSource == DataSource.MEMORY_CACHE) {
                    imageAlpha.snapTo(1F)
                } else {
                    imageAlpha.animateTo(1F, fastAnimationSpec())
                }
            }
            is ErrorResult -> {
                errorVisible = true
            }
        }
    }
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Image
            }
            .then(modifier)
            .then(sizeResolver),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .solidColorBackground(colorScheme.surfaceContainerLowest),
        )
        val imagePainter = imagePainter
        if (imagePainter != null) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = imageAlpha.value
                    }
                    .matchParentSize()
                    .paint(
                        painter = imagePainter,
                        sizeToIntrinsics = false,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                    ),
            )
        }
        if (errorVisible) {
            Icon(
                painter = painterResource(R.drawable.ic_image_error),
                contentDescription = contentDescription,
                tint = colorScheme.onBackground,
            )
        }
    }
}

@Composable
fun SketchesPreviewAsyncImage(
    data: MediaData,
    contentDescription: String,
    modifier: Modifier = Modifier,
    zoomState: ZoomState = rememberZoomState(),
    onTap: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val contentAlpha = remember { Animatable(0F).apply { updateBounds(0F, 1F) } }
    var imagePainter by remember { mutableStateOf<Painter?>(null, referentialEqualityPolicy()) }
    var image by remember { mutableStateOf<Image?>(null, referentialEqualityPolicy()) }
    var placeholderVisible by remember { mutableStateOf(true) }
    var errorVisible by remember { mutableStateOf(false) }
    LaunchedEffect(data, context) {
        contentAlpha.snapTo(0F)
        imagePainter = null
        image = null
        placeholderVisible = true
        errorVisible = false
        val imageRequest = ImageRequest.Builder(context)
            .data(data)
            .size(SizeResolver.ORIGINAL)
            .scale(Scale.FIT)
            .allowLocalDiskCache(false)
            .build()
        val imageResult = context.imageLoader.execute(imageRequest)
        when (imageResult) {
            is SuccessResult -> {
                val resultImage = imageResult.image
                image = resultImage
                imagePainter = resultImage.asPainter(context, FilterQuality.High)
                contentAlpha.animateTo(1F, slowAnimationSpec())
                placeholderVisible = false
            }
            is ErrorResult -> {
                errorVisible = true
                contentAlpha.animateTo(1F, defaultAnimationSpec())
            }
        }
    }
    DisposableEffect(image) {
        val currentImage = image
        if (currentImage is DrawableImage) {
            val drawable = currentImage.drawable
            if (drawable is AndroidAnimatable) {
                drawable.start()
            }
        }
        onDispose {
            when {
                currentImage is DrawableImage -> {
                    val drawable = currentImage.drawable
                    if (drawable is AndroidAnimatable) {
                        drawable.stop()
                    }
                }
                currentImage is BitmapImage -> {
                    val bitmap = currentImage.bitmap
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Image
            }
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (placeholderVisible) {
            MediaPreviewPlaceholder(data)
        }
        val imagePainter = imagePainter
        if (imagePainter != null) {
            SketchesZoomableBox(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = contentAlpha.value
                    }
                    .matchParentSize(),
                zoomState = zoomState,
                onTap = onTap,
            ) {
                val size = imagePainter.intrinsicSize
                if (size != Size.Zero && size != Size.Unspecified) {
                    val ratio = size.width / size.height
                    Box(
                        modifier = Modifier
                            .zoomable()
                            .aspectRatio(
                                ratio = ratio,
                                matchHeightConstraintsFirst = ratio < 1F,
                            )
                            .paint(
                                painter = imagePainter,
                                sizeToIntrinsics = false,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center,
                            ),
                    )
                }
            }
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
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}
