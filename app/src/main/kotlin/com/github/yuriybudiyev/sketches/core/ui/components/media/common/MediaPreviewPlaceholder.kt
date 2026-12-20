/*
 * MIT License
 *
 * Copyright (c) 2026 Yuriy Budiyev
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

package com.github.yuriybudiyev.sketches.core.ui.components.media.common

import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.Build
import androidx.annotation.DeprecatedSinceApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.BitmapImage
import coil3.compose.asPainter
import com.github.yuriybudiyev.sketches.core.data.model.MediaData
import com.github.yuriybudiyev.sketches.core.imageloader.components.cache.imageMemoryCache
import com.github.yuriybudiyev.sketches.core.media.createBlurredBitmap
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.RecyclingBitmapPainter
import com.github.yuriybudiyev.sketches.core.ui.graphics.RememberObserverPainterWrapper
import com.github.yuriybudiyev.sketches.core.ui.utils.isNotEmpty

@Composable
fun MediaPreviewPlaceholder(
    data: MediaData?,
    modifier: Modifier = Modifier,
) {
    if (data == null) {
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaPreviewPlaceholderImpl31(data, modifier)
    } else {
        MediaPreviewPlaceholderImpl(data, modifier)
    }
}

@Composable
private fun MediaPreviewPlaceholderImpl31(
    data: MediaData,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val painter = remember(data, context) {
        context.imageMemoryCache[data]?.run { image.asPainter(context, FilterQuality.High) }
    }
    if (painter == null) {
        return
    }
    val imageSize = painter.intrinsicSize
    if (imageSize.isNotEmpty()) {
        val imageAspectRatio = imageSize.width / imageSize.height
        Box(
            modifier = modifier
                .aspectRatio(
                    ratio = imageAspectRatio,
                    matchHeightConstraintsFirst = imageAspectRatio < 1F,
                )
                .blur(
                    radius = LocalDimens.current.placeholderBlurRadius,
                    edgeTreatment = BlurredEdgeTreatment.Rectangle,
                )
                .paint(
                    painter = painter,
                    sizeToIntrinsics = false,
                    alignment = Alignment.Center,
                    contentScale = ContentScale.Fit,
                ),
        )
    }
}

@Composable
@DeprecatedSinceApi(Build.VERSION_CODES.S)
private fun MediaPreviewPlaceholderImpl(
    data: MediaData,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val image = remember(data, context) { context.imageMemoryCache[data]?.image }
    if (image == null) {
        return
    }
    val painterWrapper = remember { RememberObserverPainterWrapper() }
    LaunchedEffect(image, context) {
        painterWrapper.painter = null
        if (image is BitmapImage) {
            val imageBitmap = image.bitmap
            val blurredBitmap = withContext(Dispatchers.Default) {
                createBlurredBitmap(
                    context = context,
                    source = imageBitmap,
                    radius = (min(imageBitmap.width, imageBitmap.height).toFloat() * 0.05F).coerceIn(1F, 25F),
                ).apply {
                    prepareToDraw()
                }
            }
            painterWrapper.painter = RecyclingBitmapPainter(blurredBitmap)
        } else {
            painterWrapper.painter = image.asPainter(context, FilterQuality.High)
        }
    }
    val size = painterWrapper.intrinsicSize
    if (size.isNotEmpty()) {
        val ratio = size.width / size.height
        Box(
            modifier = modifier
                .aspectRatio(
                    ratio = ratio,
                    matchHeightConstraintsFirst = ratio < 1F,
                )
                .paint(
                    painter = painterWrapper,
                    sizeToIntrinsics = false,
                    alignment = Alignment.Center,
                    contentScale = ContentScale.Fit,
                ),
        )
    }
}
