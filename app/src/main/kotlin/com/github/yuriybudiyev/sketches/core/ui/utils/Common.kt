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

package com.github.yuriybudiyev.sketches.core.ui.utils

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

enum class ScrollDirection {
    Forward,
    Backward,
    None,
}

@Stable
fun Size.isNotEmpty(): Boolean =
    isSpecified && width > 0F && height > 0F

@Stable
fun IntSize.isNotEmpty(): Boolean =
    width > 0 && height > 0

@Stable
fun Size.mainAxis(orientation: Orientation): Float =
    when (orientation) {
        Orientation.Vertical -> height
        Orientation.Horizontal -> width
    }

@Stable
fun IntSize.mainAxis(orientation: Orientation): Int =
    when (orientation) {
        Orientation.Vertical -> height
        Orientation.Horizontal -> width
    }

@Stable
fun Offset.mainAxis(orientation: Orientation): Float =
    when (orientation) {
        Orientation.Vertical -> y
        Orientation.Horizontal -> x
    }

@Stable
fun IntOffset.mainAxis(orientation: Orientation): Int =
    when (orientation) {
        Orientation.Vertical -> y
        Orientation.Horizontal -> x
    }

@Immutable
class DefaultLazyLayoutCacheWindow: LazyLayoutCacheWindow {

    override val isNonScrollCachingEnabled: Boolean
        get() = true

    override fun Density.calculateAheadWindow(viewport: Int): Int =
        viewport / 4

    override fun Density.calculateBehindWindow(viewport: Int): Int =
        viewport / 4

    override fun equals(other: Any?): Boolean =
        other === this || other is DefaultLazyLayoutCacheWindow

    override fun hashCode(): Int =
        1

    override fun toString(): String =
        "DefaultLazyLayoutCacheWindow"
}
