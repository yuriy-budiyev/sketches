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

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency

@Composable
fun SketchesSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    thumbColor: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = MaterialTheme.colorScheme.onBackground.withLowTransparency(),
) {
    val sliderState = rememberSliderState().also { state ->
        state.value = value
    }
    val interactionSource = remember { MutableInteractionSource() }
    val trackHeight = 4.dp
    val colors = SliderDefaults.colors(
        thumbColor = thumbColor,
        activeTrackColor = trackColor,
        activeTickColor = trackColor,
        inactiveTrackColor = trackColor,
        inactiveTickColor = trackColor,
        disabledThumbColor = thumbColor,
        disabledActiveTrackColor = trackColor,
        disabledActiveTickColor = trackColor,
        disabledInactiveTrackColor = trackColor,
        disabledInactiveTickColor = trackColor,
    )
    val dimens = LocalDimens.current
    Slider(
        state = sliderState,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = Modifier
            .requiredSizeIn(
                minWidth = dimens.actionButtonSize,
                minHeight = maxOf(trackHeight, dimens.actionButtonSize),
            )
            .then(modifier),
        interactionSource = interactionSource,
        colors = colors,
        thumb = { _ ->
            Box(
                modifier = Modifier
                    .size(dimens.actionButtonSize)
                    .hoverable(interactionSource = interactionSource)
                    .pointerHoverIcon(icon = PointerIcon.Hand)
                    .clip(CircleShape)
                    .indication(
                        interactionSource = interactionSource,
                        indication = ripple(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(
                            width = 20.dp,
                            height = 20.dp,
                        )
                        .background(
                            color = colors.thumbColor,
                            shape = CircleShape,
                        ),
                )
            }
        },
        track = { state ->
            SliderDefaults.Track(
                sliderState = state,
                modifier = Modifier.height(trackHeight),
                thumbTrackGapSize = 0.dp,
                trackInsideCornerSize = 0.dp,
                drawStopIndicator = null,
                colors = colors,
            )
        },
    )
}
