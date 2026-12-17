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

package com.github.yuriybudiyev.sketches.core.ui.components

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoundEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency

@Composable
fun SketchesPopupHint(
    text: String,
    position: HintPosition,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val dimens = LocalDimens.current
    val positionProvider = remember(position) { HintPositionProvider(position) }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            securePolicy = SecureFlagPolicy.Inherit,
            excludeFromSystemGesture = true,
            clippingEnabled = true,
        ),
    ) {
        Box(
            modifier = modifier
                .padding(all = 8.dp)
                .dropShadow(
                    shape = shapes.extraSmall,
                    shadow = Shadow(
                        radius = dimens.shadowBlurRadius,
                        color = colorScheme.scrim.withLowTransparency(),
                    ),
                ),
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = colorScheme.surfaceContainerHigh,
                        shape = shapes.extraSmall,
                    )
                    .padding(
                        horizontal = 8.dp,
                        vertical = 4.dp,
                    ),
            ) {
                Text(
                    text = text,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 16.sp,
                )
            }
        }
    }
}

enum class HintPosition {
    Above,
    Below,
    Start,
    End,
}

@Immutable
private class HintPositionProvider(private val position: HintPosition): PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset =
        when (position) {
            HintPosition.Above -> {
                calculatePositionAbove(anchorBounds, windowSize, popupContentSize)
            }
            HintPosition.Below -> {
                calculatePositionBelow(anchorBounds, windowSize, popupContentSize)
            }
            HintPosition.Start -> {
                when (layoutDirection) {
                    LayoutDirection.Ltr -> {
                        calculatePositionLeft(anchorBounds, popupContentSize)
                    }
                    LayoutDirection.Rtl -> {
                        calculatePositionRight(anchorBounds, windowSize, popupContentSize)
                    }
                }
            }
            HintPosition.End -> {
                when (layoutDirection) {
                    LayoutDirection.Ltr -> {
                        calculatePositionRight(anchorBounds, windowSize, popupContentSize)
                    }
                    LayoutDirection.Rtl -> {
                        calculatePositionLeft(anchorBounds, popupContentSize)
                    }
                }
            }
        }

    private fun calculatePositionAbove(
        anchorBounds: IntRect,
        windowSize: IntSize,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        when {
            x < 0 -> {
                x = 0
            }
            x + popupContentSize.width > windowSize.width -> {
                x = windowSize.width - popupContentSize.width
            }
        }
        var y = anchorBounds.top - popupContentSize.height
        if (y < 0) {
            y = anchorBounds.bottom
        }
        return IntOffset(x, y)
    }

    private fun calculatePositionBelow(
        anchorBounds: IntRect,
        windowSize: IntSize,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        when {
            x < 0 -> {
                x = 0
            }
            x + popupContentSize.width > windowSize.width -> {
                x = windowSize.width - popupContentSize.width
            }
        }
        var y = anchorBounds.bottom
        if (y + popupContentSize.height > windowSize.height) {
            y = anchorBounds.top - popupContentSize.height
        }
        return IntOffset(x, y)
    }

    private fun calculatePositionLeft(
        anchorBounds: IntRect,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.left - popupContentSize.width
        if (x < 0) {
            x = 0
        }
        val y = (anchorBounds.top + anchorBounds.bottom - popupContentSize.height) / 2
        return IntOffset(x, y)
    }

    private fun calculatePositionRight(
        anchorBounds: IntRect,
        windowSize: IntSize,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.right
        if (x + popupContentSize.width > windowSize.width) {
            x = windowSize.width - popupContentSize.width
        }
        val y = (anchorBounds.top + anchorBounds.bottom - popupContentSize.height) / 2
        return IntOffset(x, y)
    }

    override fun equals(other: Any?): Boolean =
        when {
            other === this -> true
            other is HintPositionProvider -> other.position == this.position
            else -> false
        }

    override fun hashCode(): Int =
        position.hashCode()

    override fun toString(): String =
        "HintPositionProvider(position=$position)"
}

fun Modifier.popupHintSupport(
    role: Role,
    text: String,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onShowHint: () -> Unit,
    onHideHint: () -> Unit,
): Modifier =
    this.then(PopupHintSupportElement(role, text, interactionSource, onClick, onShowHint, onHideHint))

private class PopupHintSupportElement(
    private val role: Role,
    private val text: String,
    private val interactionSource: MutableInteractionSource,
    private val onClick: () -> Unit,
    private val onShowHint: () -> Unit,
    private val onHideHint: () -> Unit,
): ModifierNodeElement<PopupHintSupportNode>() {

    override fun InspectorInfo.inspectableProperties() {
        name = "popupHintSupport"
        properties["role"] = role
        properties["text"] = text
        properties["interactionSource"] = interactionSource
        properties["onClick"] = onClick
        properties["onShowHint"] = onShowHint
        properties["onHideHint"] = onHideHint
    }

    override fun create(): PopupHintSupportNode =
        PopupHintSupportNode(role, text, interactionSource, onClick, onShowHint, onHideHint)

    override fun update(node: PopupHintSupportNode) {
        node.update(role, text, interactionSource, onClick, onShowHint, onHideHint)
    }

    override fun equals(other: Any?): Boolean =
        when {
            other === this -> true
            other is PopupHintSupportElement ->
                other.role == this.role &&
                    other.text == this.text &&
                    other.interactionSource === this.interactionSource &&
                    other.onClick === this.onClick &&
                    other.onShowHint === this.onShowHint &&
                    other.onHideHint === this.onHideHint
            else -> false
        }

    override fun hashCode(): Int {
        var result = 17
        result = 31 * result + role.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + interactionSource.hashCode()
        result = 31 * result + onClick.hashCode()
        result = 31 * result + onShowHint.hashCode()
        result = 31 * result + onHideHint.hashCode()
        return result
    }

    override fun toString(): String =
        "PopupHintSupportElement(role=$role, text='$text', interactionSource=$interactionSource, " +
            "onClick=$onClick, onShowHint=$onShowHint, onHideHint=$onHideHint)"
}

private class PopupHintSupportNode(
    private var role: Role,
    private var text: String,
    private var interactionSource: MutableInteractionSource,
    private var onClick: () -> Unit,
    private var onShowHint: () -> Unit,
    private var onHideHint: () -> Unit,
): DelegatingNode(), SemanticsModifierNode, CompositionLocalConsumerModifierNode {

    fun update(
        role: Role,
        text: String,
        interactionSource: MutableInteractionSource,
        onClick: () -> Unit,
        onShowHint: () -> Unit,
        onHideHint: () -> Unit,
    ) {
        var semanticsChanged = false
        var pointerInputChanged = false
        if (this.role != role) {
            this.role = role
            semanticsChanged = true
        }
        if (this.text != text) {
            this.text = text
            semanticsChanged = true
        }
        if (this.interactionSource !== interactionSource) {
            this.interactionSource = interactionSource
            pointerInputChanged = true
        }
        if (this.onClick !== onClick) {
            this.onClick = onClick
            semanticsChanged = true
            pointerInputChanged = true
        }
        if (this.onShowHint !== onShowHint) {
            this.onShowHint = onShowHint
            semanticsChanged = true
            pointerInputChanged = true
        }
        if (this.onHideHint !== onHideHint) {
            this.onHideHint = onHideHint
            pointerInputChanged = true
        }
        if (semanticsChanged) {
            invalidateSemantics()
        }
        if (pointerInputChanged) {
            pointerInputModifierNode.resetPointerInputHandler()
        }
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        role = this@PopupHintSupportNode.role
        contentDescription = text
        onLongClick {
            hideHintJob?.cancel()
            coroutineScope.launch {
                onShowHint()
            }
            true
        }
        onClick {
            currentValueOf(LocalSoundEffect).playClickSound()
            coroutineScope.launch {
                onClick()
            }
            true
        }
    }

    private var hideHintJob: Job? = null

    private val pointerInputModifierNode: SuspendingPointerInputModifierNode = delegate(
        SuspendingPointerInputModifierNode {
            detectTapGestures(
                onPress = { offset ->
                    val press = PressInteraction.Press(offset)
                    coroutineScope.launch {
                        interactionSource.emit(press)
                    }
                    val released = tryAwaitRelease()
                    coroutineScope.launch {
                        interactionSource.emit(
                            if (released) {
                                PressInteraction.Release(press)
                            } else {
                                PressInteraction.Cancel(press)
                            },
                        )
                    }
                    hideHintJob?.cancel()
                    hideHintJob = coroutineScope.launch {
                        delay(timeMillis = 1500L)
                        onHideHint()
                    }
                },
                onLongPress = {
                    currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.LongPress)
                    hideHintJob?.cancel()
                    coroutineScope.launch {
                        onShowHint()
                    }
                },
                onTap = {
                    currentValueOf(LocalSoundEffect).playClickSound()
                    coroutineScope.launch {
                        onClick()
                    }
                },
            )
        },
    )

    override fun onDetach() {
        hideHintJob?.cancel()
    }
}
