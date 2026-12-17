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

package com.github.yuriybudiyev.sketches.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import com.github.yuriybudiyev.sketches.core.ui.animation.fastAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens

@Composable
fun SketchesActionButton(
    icon: Painter,
    hint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconColor: Color = MaterialTheme.colorScheme.onBackground,
    hintPosition: HintPosition = HintPosition.Start,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val dimens = LocalDimens.current
    var hintVisible by remember { mutableStateOf(false) }
    val hintAlpha by animateFloatAsState(
        targetValue = if (hintVisible) 1F else 0F,
        animationSpec = fastAnimationSpec(),
    )
    val hintInComposition by remember { computedStateOf { hintVisible || hintAlpha > 0F } }
    Box(
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (hintInComposition) {
            SketchesPopupHint(
                text = hint,
                position = hintPosition,
                onDismissRequest = {
                    hintVisible = false
                },
                modifier = Modifier.graphicsLayer {
                    alpha = hintAlpha
                },
            )
        }
        Box(
            Modifier
                .popupHintSupport(
                    role = Role.Button,
                    text = hint,
                    interactionSource = interactionSource,
                    onClick = onClick,
                    onShowHint = {
                        hintVisible = true
                    },
                    onHideHint = {
                        hintVisible = false
                    },
                )
                .size(dimens.actionButtonSize)
                .clip(CircleShape)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(),
                )
                .then(modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = hint,
                tint = iconColor,
            )
        }
    }
}
