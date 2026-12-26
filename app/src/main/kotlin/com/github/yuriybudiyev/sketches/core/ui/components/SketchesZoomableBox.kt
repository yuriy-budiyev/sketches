/*
 * MIT License
 *
 * Copyright (c) 2025 Yuriy Budiyev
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

import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import android.os.Parcelable
import androidx.collection.LongLongPair
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastCoerceAtLeast
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import com.github.yuriybudiyev.sketches.core.platform.log.logDebug
import com.github.yuriybudiyev.sketches.core.ui.animation.DefaultSpringDampingRatio
import com.github.yuriybudiyev.sketches.core.ui.animation.DefaultSpringStiffness

@Composable
fun rememberSketchesZoomableBoxState(
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): SketchesZoomableBoxState =
    rememberSaveable(coroutineScope, saver = SketchesZoomableBoxStateImplSaver(coroutineScope)) {
        SketchesZoomableBoxStateImpl(coroutineScope)
    }

@Stable
sealed interface SketchesZoomableBoxState {

    val isZoomed: Boolean

    var maxZoom: Float

    var doubleTapZoom: Float

    fun zoom()

    fun unzoom()
}

@Composable
fun SketchesZoomableBox(
    modifier: Modifier = Modifier,
    state: SketchesZoomableBoxState = rememberSketchesZoomableBoxState(),
    onTap: (() -> Unit)? = null,
    content: @Composable SketchesZoomableBoxScope.() -> Unit,
) {
    require(state is SketchesZoomableBoxStateImpl) {
        "state should be obtained only by call to rememberSketchesZoomableBoxState"
    }
    val onTap by rememberUpdatedState(onTap)
    Box(
        modifier = modifier
            .onSizeChanged { size ->
                state.containerSize = size.toSize()
            }
            .clipToBounds()
            .pointerInput(state) {
                detectTransformGestures(
                    onGesture = { centroid, pan, zoom ->
                        val scale = state.scale
                        invalidateZoom(
                            target = centroid,
                            shift = pan,
                            containerSize = state.containerSize,
                            contentSize = state.contentSize,
                            currentScale = scale,
                            currentOffsetX = state.offsetX,
                            currentOffsetY = state.offsetY,
                            newScale = (scale * zoom).fastCoerceIn(
                                minimumValue = 1F,
                                maximumValue = state.maxZoom,
                            ),
                        ) { newScale, newOffsetX, newOffsetY ->
                            state.snapTo(newScale, newOffsetX, newOffsetY)
                        }
                    },
                    onPointerInputChange = { change ->
                        if (state.scale > 1F) {
                            change.consume()
                        }
                    },
                )
            }
            .pointerInput(state) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        state.toggleZoom(tapOffset)
                    },
                    onTap = {
                        onTap?.invoke()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val scope = remember(state) {
            SketchesZoomableBoxScopeImpl(this, state)
        }
        scope.content()
    }
}

@Stable
@LayoutScopeMarker
sealed interface SketchesZoomableBoxScope: BoxScope {

    /**
     * Connects the element with [SketchesZoomableBox] to enable zoom.
     * Only one element in the scope can be zoomable.
     */
    @Stable
    fun Modifier.zoomable(): Modifier
}

@Stable
private class SketchesZoomableBoxScopeImpl(
    private val boxScope: BoxScope,
    private val state: SketchesZoomableBoxStateImpl,
): SketchesZoomableBoxScope {

    @Stable
    override fun Modifier.zoomable(): Modifier =
        this
            .align(Alignment.Center)
            .onSizeChanged { size ->
                state.contentSize = size.toSize()
            }
            .graphicsLayer {
                val offsetX = state.offsetX
                val offsetY = state.offsetY
                val scale = state.scale
                translationX = offsetX
                translationY = offsetY
                scaleX = scale
                scaleY = scale
            }

    @Stable
    override fun Modifier.align(alignment: Alignment): Modifier =
        with(boxScope) { align(alignment) }

    @Stable
    override fun Modifier.matchParentSize(): Modifier =
        with(boxScope) { matchParentSize() }
}

@Stable
private class SketchesZoomableBoxStateImpl(
    private val coroutineScope: CoroutineScope,
): SketchesZoomableBoxState {

    override val isZoomed: Boolean by computedStateOf { scaleState.floatValue > 1F }

    override var maxZoom: Float
        get() = maxZoomState.floatValue
        set(value) {
            require(value >= 1F) { "maxZoom can't be less than 1.0" }
            maxZoomState.floatValue = value
        }

    override var doubleTapZoom: Float
        get() = doubleTapZoomState.floatValue
        set(value) {
            require(value in 1F..maxZoom) { "doubleTapZoom should be in 1.0 to maxZoom range" }
            doubleTapZoomState.floatValue = value
        }

    override fun zoom() {
        if (animatable.isRunning || scaleState.floatValue > 1F) {
            return
        }
        val containerSize = Size(containerSizeState.longValue)
        val contentSize = Size(contentSizeState.longValue)
        if (containerSize.isEmpty() || contentSize.isEmpty()) {
            return
        }
        zoomInternal(containerSize.center, containerSize, contentSize)
    }

    private fun zoomInternal(offset: Offset, containerSize: Size, contentSize: Size) {
        val newScale = (doubleTapZoomState.floatValue * scaleModifierState.floatValue)
            .fastCoerceAtMost(maxZoomState.floatValue * scaleModifierState.floatValue)
            .fastCoerceAtLeast(1F)
        invalidateZoom(
            target = offset,
            shift = Offset.Zero,
            containerSize = containerSize,
            contentSize = contentSize,
            currentScale = scaleState.floatValue,
            currentOffsetX = offsetXState.floatValue,
            currentOffsetY = offsetYState.floatValue,
            newScale = newScale,
        ) { newScale, newOffsetX, newOffsetY ->
            animateTo(newScale, newOffsetX, newOffsetY)
        }
    }

    override fun unzoom() {
        if (animatable.isRunning || scaleState.floatValue == 1F) {
            return
        }
        val containerSize = Size(containerSizeState.longValue)
        val contentSize = Size(contentSizeState.longValue)
        if (containerSize.isEmpty() || contentSize.isEmpty()) {
            return
        }
        unzoomInternal(containerSize.center, containerSize, contentSize)
    }

    private fun unzoomInternal(offset: Offset, containerSize: Size, contentSize: Size) {
        invalidateZoom(
            target = offset,
            shift = Offset.Zero,
            containerSize = containerSize,
            contentSize = contentSize,
            currentScale = scaleState.floatValue,
            currentOffsetX = offsetXState.floatValue,
            currentOffsetY = offsetYState.floatValue,
            newScale = 1F,
        ) { newScale, newOffsetX, newOffsetY ->
            animateTo(newScale, newOffsetX, newOffsetY)
        }
    }

    fun toggleZoom(offset: Offset) {
        if (animatable.isRunning) {
            return
        }
        val containerSize = Size(containerSizeState.longValue)
        val contentSize = Size(contentSizeState.longValue)
        if (containerSize.isEmpty() || contentSize.isEmpty()) {
            return
        }
        if (scaleState.floatValue > 1F) {
            unzoomInternal(offset, containerSize, contentSize)
        } else {
            zoomInternal(offset, containerSize, contentSize)
        }
    }

    val scale: Float
        get() = scaleState.floatValue

    val offsetX: Float
        get() = offsetXState.floatValue

    val offsetY: Float
        get() = offsetYState.floatValue

    var containerSize: Size
        get() = Size(containerSizeState.longValue)
        set(value) {
            containerSizeState.longValue = value.packedValue
        }

    var contentSize: Size
        get() = Size(contentSizeState.longValue)
        set(value) {
            contentSizeState.longValue = value.packedValue
        }

    fun snapTo(newScale: Float, newOffsetX: Float, newOffsetY: Float) {
        coroutineScope.launch {
            if (animatable.isRunning) {
                animatable.stop()
            }
            scaleState.floatValue = newScale
            offsetXState.floatValue = newOffsetX
            offsetYState.floatValue = newOffsetY
        }
    }

    fun animateTo(newScale: Float, newOffsetX: Float, newOffsetY: Float) {
        coroutineScope.launch {
            val oldScale = scaleState.floatValue
            val oldOffsetX = offsetXState.floatValue
            val oldOffsetY = offsetYState.floatValue
            animatable.snapTo(0F)
            animatable.animateTo(1F, animationSpec) {
                val fraction = value
                scaleState.floatValue = lerp(oldScale, newScale, fraction)
                offsetXState.floatValue = lerp(oldOffsetX, newOffsetX, fraction)
                offsetYState.floatValue = lerp(oldOffsetY, newOffsetY, fraction)
            }
        }
    }

    fun setZoom(centroid: Offset, pan: Offset, zoom: Float) {
        coroutineScope.launch {
            val containerSize = Size(containerSizeState.longValue)
            val contentSize = Size(contentSizeState.longValue)
            if (containerSize.isEmpty() || contentSize.isEmpty()) {
                return@launch
            }
            if (animatable.isRunning) {
                animatable.stop()
            }
            val scale = scaleState.floatValue
            invalidateZoom(
                target = centroid,
                shift = pan,
                containerSize = containerSize,
                contentSize = contentSize,
                currentScale = scale,
                currentOffsetX = offsetXState.floatValue,
                currentOffsetY = offsetYState.floatValue,
                newScale = (scale * zoom)
                    .fastCoerceAtMost(maxZoomState.floatValue * scaleModifierState.floatValue)
                    .fastCoerceAtLeast(1F),
            ) { newScale, newOffsetX, newOffsetY ->
                scaleState.floatValue = newScale
                offsetXState.floatValue = newOffsetX
                offsetYState.floatValue = newOffsetY
            }
        }
    }

    private val maxZoomState: MutableFloatState = mutableFloatStateOf(25F)

    private val doubleTapZoomState: MutableFloatState = mutableFloatStateOf(3F)

    private val scaleState: MutableFloatState = mutableFloatStateOf(1F)

    private val offsetXState: MutableFloatState = mutableFloatStateOf(0F)

    private val offsetYState: MutableFloatState = mutableFloatStateOf(0F)

    private val containerSizeState: MutableLongState = mutableLongStateOf(Size.Zero.packedValue)

    private val contentSizeState: MutableLongState = mutableLongStateOf(Size.Zero.packedValue)

    private val scaleModifierState: MutableFloatState = mutableFloatStateOf(0F)

    private val animatable: Animatable<Float, AnimationVector1D> =
        Animatable(
            initialValue = 0F,
            typeConverter = Float.VectorConverter,
            visibilityThreshold = ZoomVisibilityThreshold,
            label = "ZoomAnimatable",
        )

    private val animationSpec: SpringSpec<Float> =
        SpringSpec(
            dampingRatio = DefaultSpringDampingRatio,
            stiffness = DefaultSpringStiffness,
            visibilityThreshold = ZoomVisibilityThreshold,
        )

    init {
        coroutineScope.launch {
            snapshotFlow { LongLongPair(containerSizeState.longValue, contentSizeState.longValue) }
                .collect { [containerSizePacked, contentSizePacked] ->
                    val containerSize = Size(containerSizePacked)
                    val contentSize = Size(contentSizePacked)
                    logDebug { "collect: $containerSize $contentSize" }
                    if (containerSize.isEmpty() || contentSize.isEmpty()) {
                        return@collect
                    }
                    val oldScaleModifier = scaleModifierState.floatValue
                    val newScaleModifier = sqrt(containerSize.area / contentSize.area)
                    scaleModifierState.floatValue = newScaleModifier
                    val oldScale = scaleState.floatValue
                    val newScale: Float
                    if (oldScale == 1F || oldScaleModifier == 0F || oldScaleModifier == newScaleModifier) {
                        newScale = oldScale
                    } else {
                        newScale = (oldScale * newScaleModifier / oldScaleModifier)
                            .fastCoerceAtMost(maxZoomState.floatValue * newScaleModifier)
                            .fastCoerceAtLeast(1F)
                    }
                    invalidateZoom(
                        target = containerSize.center,
                        shift = Offset.Zero,
                        containerSize = containerSize,
                        contentSize = contentSize,
                        currentScale = oldScale,
                        currentOffsetX = offsetXState.floatValue,
                        currentOffsetY = offsetYState.floatValue,
                        newScale = newScale,
                    ) { newScale, newOffsetX, newOffsetY ->
                        snapTo(newScale, newOffsetX, newOffsetY)
                    }
                }
        }
    }

    companion {

        private const val ZoomVisibilityThreshold: Float = 0.001F
    }

    fun getConfig(): SketchesZoomableBoxStateImplConfig =
        SketchesZoomableBoxStateImplConfig(
            maxZoom = maxZoomState.floatValue,
            doubleTapZoom = doubleTapZoomState.floatValue,
            scale = scaleState.floatValue,
            scaleModifier = scaleModifierState.floatValue,
            offsetX = offsetXState.floatValue,
            offsetY = offsetYState.floatValue,
        )

    fun setConfig(config: SketchesZoomableBoxStateImplConfig) {
        maxZoomState.floatValue = config.maxZoom
        doubleTapZoomState.floatValue = config.doubleTapZoom
        scaleState.floatValue = config.scale
        scaleModifierState.floatValue = config.scaleModifier
        offsetXState.floatValue = config.offsetX
        offsetYState.floatValue = config.offsetY
    }
}

private class SketchesZoomableBoxStateImplSaver(
    private val coroutineScope: CoroutineScope,
): Saver<SketchesZoomableBoxStateImpl, SketchesZoomableBoxStateImplConfig> {

    override fun SaverScope.save(value: SketchesZoomableBoxStateImpl): SketchesZoomableBoxStateImplConfig =
        value.getConfig()

    override fun restore(value: SketchesZoomableBoxStateImplConfig): SketchesZoomableBoxStateImpl =
        SketchesZoomableBoxStateImpl(coroutineScope).apply { setConfig(value) }
}

@Parcelize
private data class SketchesZoomableBoxStateImplConfig(
    val maxZoom: Float,
    val doubleTapZoom: Float,
    val scale: Float,
    val scaleModifier: Float,
    val offsetX: Float,
    val offsetY: Float,
): Parcelable

@Stable
private inline val Size.area: Float
    get() = width * height

private inline fun invalidateZoom(
    target: Offset,
    shift: Offset,
    containerSize: Size,
    contentSize: Size,
    currentScale: Float,
    currentOffsetX: Float,
    currentOffsetY: Float,
    newScale: Float,
    invalidate: (newScale: Float, newOffsetX: Float, newOffsetY: Float) -> Unit,
) {
    contract {
        callsInPlace(invalidate, InvocationKind.EXACTLY_ONCE)
    }
    val scaleFactor = newScale / currentScale
    val relativeTarget = containerSize.center - target
    val maxOffsetX = (containerSize.width - (contentSize.width * newScale)) / 2F
    val newOffsetX = if (maxOffsetX < 0F) {
        (((currentOffsetX + relativeTarget.x) * scaleFactor) - relativeTarget.x + shift.x)
            .fastCoerceIn(
                minimumValue = +maxOffsetX,
                maximumValue = -maxOffsetX,
            )
    } else {
        0F
    }
    val maxOffsetY = (containerSize.height - (contentSize.height * newScale)) / 2F
    val newOffsetY = if (maxOffsetY < 0F) {
        (((currentOffsetY + relativeTarget.y) * scaleFactor) - relativeTarget.y + shift.y)
            .fastCoerceIn(
                minimumValue = +maxOffsetY,
                maximumValue = -maxOffsetY,
            )
    } else {
        0F
    }
    invalidate(
        newScale,
        newOffsetX,
        newOffsetY,
    )
}

private suspend inline fun PointerInputScope.detectTransformGestures(
    crossinline onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    crossinline onPointerInputChange: (change: PointerInputChange) -> Unit,
) {
    awaitEachGesture {
        var zoom = 1F
        var pan = Offset.Zero
        var pastTouchSlop = false
        val touchSlop = viewConfiguration.touchSlop
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val canceled = event.changes.fastAny { change -> change.isConsumed }
            if (!canceled) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (!pastTouchSlop) {
                    zoom *= zoomChange
                    pan += panChange
                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                    val zoomMotion = abs(1 - zoom) * centroidSize
                    val panMotion = pan.getDistance()
                    if (zoomMotion > touchSlop || panMotion > touchSlop) {
                        pastTouchSlop = true
                    }
                }
                if (pastTouchSlop) {
                    if (zoomChange != 1F || panChange != Offset.Zero) {
                        val centroid = event.calculateCentroid(useCurrent = true)
                        onGesture(
                            centroid,
                            panChange,
                            zoomChange,
                        )
                    }
                    event.changes.fastForEach { change ->
                        onPointerInputChange(change)
                    }
                }
            }
        } while (!canceled && event.changes.fastAny { change -> change.pressed })
    }
}
