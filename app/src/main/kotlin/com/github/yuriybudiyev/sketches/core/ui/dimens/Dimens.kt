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

package com.github.yuriybudiyev.sketches.core.ui.dimens

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
interface Dimens {
    val material3AppBarHeight: Dp
    val navBarHeight: Dp
    val navRailWidth: Dp
    val navBarIndicatorWidth: Dp
    val navBarIndicatorHeight: Dp
    val lazyGridOverlayTop: Dp
    val lazyGridOverlayBottom: Dp
    val lazyGridItemSize: Dp
    val lazyGridItemSpacing: Dp
    val mediaBarHeight: Dp
    val mediaGridIconPadding: Dp
    val mediaBarItemSize: Dp
    val mediaItemBorderThickness: Dp
    val mediaBarItemSpacing: Dp
    val mediaBarVideoIconPadding: Dp
    val placeholderBlurRadius: Dp
    val errorShadowBlurRadius: Dp
    val shadowBlurRadius: Dp
    val actionButtonSize: Dp
}

val LocalDimens: ProvidableCompositionLocal<Dimens> =
    staticCompositionLocalOf { error("CompositionLocal LocalDimens not present") }

@Stable
fun defaultDimens(): Dimens =
    DefaultDimens

@Immutable
private data object DefaultDimens: Dimens {
    override val material3AppBarHeight: Dp = 64.dp
    override val navBarHeight: Dp = material3AppBarHeight
    override val navRailWidth: Dp = 72.dp
    override val navBarIndicatorWidth: Dp = 56.dp
    override val navBarIndicatorHeight: Dp = 32.dp
    override val lazyGridOverlayTop: Dp = material3AppBarHeight
    override val lazyGridOverlayBottom: Dp = navBarHeight
    override val lazyGridItemSize: Dp = 108.dp
    override val lazyGridItemSpacing: Dp = 1.dp
    override val mediaGridIconPadding: Dp = 4.dp
    override val mediaBarHeight: Dp = material3AppBarHeight
    override val mediaBarItemSize: Dp = 56.dp
    override val mediaItemBorderThickness: Dp = 1.dp
    override val mediaBarItemSpacing: Dp = 1.dp
    override val mediaBarVideoIconPadding: Dp = 2.dp
    override val placeholderBlurRadius: Dp = 8.dp
    override val errorShadowBlurRadius: Dp = 8.dp
    override val shadowBlurRadius: Dp = 4.dp
    override val actionButtonSize: Dp = 48.dp
}
