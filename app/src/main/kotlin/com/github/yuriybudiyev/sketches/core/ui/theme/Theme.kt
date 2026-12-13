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

package com.github.yuriybudiyev.sketches.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.github.yuriybudiyev.sketches.core.ui.animation.defaultMotionScheme

@Composable
fun DefaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme,
        motionScheme = defaultMotionScheme(),
        content = content,
    )
}

private val DarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF6B69D6),
        onPrimary = Color(0xFFFFFFFF),
        scrim = Color(0xFF000000),
        primaryContainer = Color(0x00000000),
        onPrimaryContainer = Color(0xFFFFFFFF),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF000000),
        onSurface = Color(0xFFFFFFFF),
        onSurfaceVariant = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFF252525),
        surfaceContainerLow = Color(0xFF252525),
        surfaceContainerLowest = Color(0xFF262626),
        outline = Color(0xFF6B69D6),
        outlineVariant = Color(0xFF6B69D6),
    )

private val LightColorScheme: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF6B69D6),
        onPrimary = Color(0xFFFFFFFF),
        scrim = Color(0xFF000000),
        primaryContainer = Color(0x00000000),
        onPrimaryContainer = Color(0xFF000000),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF000000),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF000000),
        onSurfaceVariant = Color(0xFF000000),
        surfaceContainerHigh = Color(0xFFFAFAFA),
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainerLowest = Color(0xFFD8D8D8),
        outline = Color(0xFF6B69D6),
        outlineVariant = Color(0xFF6B69D6),
    )
