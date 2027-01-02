/*
 * MIT License
 *
 * Copyright (c) 2027 Yuriy Budiyev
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

@file:Suppress("unused")

package com.github.yuriybudiyev.sketches.core.ui.utils

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

@Stable
inline val Size.area: Float
    get() = width * height

@Stable
inline val IntSize.area: Int
    get() = width * height

@Stable
inline fun Size.isNotEmpty(): Boolean =
    !isEmpty()

@Stable
inline fun IntSize.isNotEmpty(): Boolean =
    !isEmpty()

@Stable
inline fun IntSize.isEmpty(): Boolean =
    (width <= 0) or (height <= 0)

@Stable
inline fun Size.mainAxis(orientation: Orientation): Float =
    when (orientation) {
        Orientation.Vertical -> height
        Orientation.Horizontal -> width
    }

@Stable
inline fun Size.crossAxis(orientation: Orientation): Float =
    when (orientation) {
        Orientation.Vertical -> width
        Orientation.Horizontal -> height
    }

@Stable
inline fun IntSize.mainAxis(orientation: Orientation): Int =
    when (orientation) {
        Orientation.Vertical -> height
        Orientation.Horizontal -> width
    }

@Stable
inline fun IntSize.crossAxis(orientation: Orientation): Int =
    when (orientation) {
        Orientation.Vertical -> width
        Orientation.Horizontal -> height
    }

@Stable
inline fun Offset.mainAxis(orientation: Orientation): Float =
    when (orientation) {
        Orientation.Vertical -> y
        Orientation.Horizontal -> x
    }

@Stable
inline fun Offset.crossAxis(orientation: Orientation): Float =
    when (orientation) {
        Orientation.Vertical -> x
        Orientation.Horizontal -> y
    }

@Stable
inline fun IntOffset.mainAxis(orientation: Orientation): Int =
    when (orientation) {
        Orientation.Vertical -> y
        Orientation.Horizontal -> x
    }

@Stable
inline fun IntOffset.crossAxis(orientation: Orientation): Int =
    when (orientation) {
        Orientation.Vertical -> x
        Orientation.Horizontal -> y
    }
