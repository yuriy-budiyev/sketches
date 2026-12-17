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

package com.github.yuriybudiyev.sketches.main.navigation

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import android.os.Parcelable
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastMap
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneInfo
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationEventState
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.github.yuriybudiyev.sketches.core.navigation.LocalNavResultStore
import com.github.yuriybudiyev.sketches.core.navigation.LocalNavSharedTransitionScope
import com.github.yuriybudiyev.sketches.core.navigation.LocalRootNavMenuController
import com.github.yuriybudiyev.sketches.core.navigation.NavRoute
import com.github.yuriybudiyev.sketches.core.navigation.RootNavMenuController
import com.github.yuriybudiyev.sketches.core.navigation.RootNavRoute
import com.github.yuriybudiyev.sketches.core.navigation.rememberNavResultStore
import com.github.yuriybudiyev.sketches.core.platform.permissions.media.OnRequestMediaAccess
import com.github.yuriybudiyev.sketches.core.platform.systembars.LocalSystemBarsController
import com.github.yuriybudiyev.sketches.core.saveable.rememberSaveableSnapshotStateList
import com.github.yuriybudiyev.sketches.core.ui.animation.DefaultAnimatedVisibility
import com.github.yuriybudiyev.sketches.core.ui.animation.fastAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.animation.slowAnimationSpec
import com.github.yuriybudiyev.sketches.core.ui.dimens.LocalDimens
import com.github.yuriybudiyev.sketches.core.ui.graphics.clipCutCircle
import com.github.yuriybudiyev.sketches.core.ui.graphics.solidColorBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.verticalGradientBackground
import com.github.yuriybudiyev.sketches.core.ui.graphics.withLowTransparency
import com.github.yuriybudiyev.sketches.feature.bookmarks.navigation.BookmarksNavRoute
import com.github.yuriybudiyev.sketches.feature.bookmarks.navigation.bookmarksNavRouteEntry
import com.github.yuriybudiyev.sketches.feature.bucket.navigation.BucketNavRoute
import com.github.yuriybudiyev.sketches.feature.bucket.navigation.bucketNavRouteEntry
import com.github.yuriybudiyev.sketches.feature.buckets.navigation.BucketsNavRoute
import com.github.yuriybudiyev.sketches.feature.buckets.navigation.bucketsNavRouteEntry
import com.github.yuriybudiyev.sketches.feature.image.navigation.ImageNavRoute
import com.github.yuriybudiyev.sketches.feature.image.navigation.imageNavRouteEntry
import com.github.yuriybudiyev.sketches.feature.images.navigation.ImagesNavRoute
import com.github.yuriybudiyev.sketches.feature.images.navigation.imagesNavRouteEntry

@Composable
fun MainNavRoot(
    modifier: Modifier = Modifier,
    onRequestMediaAccess: OnRequestMediaAccess,
) {
    val rootRoutes = remember {
        listOf(
            ImagesNavRoute,
            BucketsNavRoute,
            BookmarksNavRoute,
        )
    }
    val initialRoute = remember { rootRoutes.first() }
    val navBackStack = rememberSaveableSnapshotStateList<NavRoute> { add(initialRoute) }
    val navEntryProvider = remember {
        entryProvider {
            imagesNavRouteEntry(
                onImageClick = { index, file ->
                    navBackStack.add(
                        ImageNavRoute(
                            data = ImageNavRoute.Data.Images(
                                imageIndex = index,
                                imageId = file.id,
                            ),
                        ),
                    )
                },
                onRequestMediaAccess = onRequestMediaAccess,
            )
            bucketsNavRouteEntry(
                onBucketClick = { _, bucket ->
                    navBackStack.add(
                        BucketNavRoute(
                            bucketId = bucket.id,
                            bucketName = bucket.name,
                        ),
                    )
                },
            )
            bookmarksNavRouteEntry(
                onImageClick = { index, file ->
                    navBackStack.add(
                        ImageNavRoute(
                            data = ImageNavRoute.Data.Bookmarks(
                                imageIndex = index,
                                imageId = file.id,
                            ),
                        ),
                    )
                },
            )
            bucketNavRouteEntry(
                onImageClick = { index, file ->
                    navBackStack.add(
                        ImageNavRoute(
                            data = ImageNavRoute.Data.Bucket(
                                imageIndex = index,
                                imageId = file.id,
                                bucketId = file.bucketId,
                            ),
                        ),
                    )
                },
            )
            imageNavRouteEntry()
        }
    }
    val saveableStateHolder = rememberSaveableStateHolder()
    val viewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    }
    val navEntryDecorator = remember(viewModelStoreOwner) {
        val viewModelStoreViewModelProvider = ViewModelProvider.create(
            store = viewModelStoreOwner.viewModelStore,
            factory = viewModelFactory { initializer { ViewModelStoreViewModel() } },
        )
        val viewModelStoreViewModel =
            viewModelStoreViewModelProvider[ViewModelStoreViewModel::class]
        return@remember NavEntryDecorator<NavRoute>(
            onPop = { contentKey ->
                if (contentKey !is RootNavRoute) {
                    viewModelStoreViewModel.clearViewModelStore(contentKey)
                    saveableStateHolder.removeState(contentKey)
                }
            },
            decorate = { navEntry ->
                saveableStateHolder.SaveableStateProvider(navEntry.contentKey) {
                    val navEntryViewModelStore =
                        viewModelStoreViewModel.getOrCreateViewModelStore(navEntry.contentKey)
                    val savedStateRegistryOwner = LocalSavedStateRegistryOwner.current
                    val childViewModelStoreOwner = remember {
                        object: ViewModelStoreOwner,
                            SavedStateRegistryOwner by savedStateRegistryOwner,
                            HasDefaultViewModelProviderFactory {

                            override val viewModelStore: ViewModelStore
                                get() = navEntryViewModelStore

                            override val defaultViewModelProviderFactory: ViewModelProvider.Factory
                                get() = SavedStateViewModelFactory()

                            override val defaultViewModelCreationExtras: CreationExtras
                                get() = MutableCreationExtras().also { extras ->
                                    extras[SAVED_STATE_REGISTRY_OWNER_KEY] = this
                                    extras[VIEW_MODEL_STORE_OWNER_KEY] = this
                                }

                            init {
                                enableSavedStateHandles()
                            }
                        }
                    }
                    CompositionLocalProvider(
                        LocalViewModelStoreOwner provides childViewModelStoreOwner,
                    ) {
                        navEntry.Content()
                    }
                }
            },
        )
    }
    val navEntries = rememberDecoratedNavEntries(
        backStack = navBackStack,
        entryDecorators = listOf(navEntryDecorator),
        entryProvider = navEntryProvider,
    )
    val navResultStore = rememberNavResultStore()
    val navMenuController = rememberRootNavMenuController()
    val systemBarsController by rememberUpdatedState(LocalSystemBarsController.current)
    val colorScheme = MaterialTheme.colorScheme
    val dimens = LocalDimens.current
    SharedTransitionScope { transitionModifier ->
        val sceneState = rememberSceneState(
            entries = navEntries,
            sceneStrategies = listOf(NavRouteSceneStrategy()),
            sharedTransitionScope = this@SharedTransitionScope,
            onBack = { navBackStack.removeLastOrNull() },
        )
        val currentScene = sceneState.currentScene
        val navEventState = rememberNavigationEventState(
            currentInfo = SceneInfo(currentScene),
            backInfo = sceneState.previousScenes.fastMap { scene -> SceneInfo(scene) },
        )
        val navMenuVisible by remember {
            computedStateOf {
                checkCurrentlyInRootOrNavigatingBackToRoot(navBackStack, navEventState) &&
                    navMenuController.isNavMenuVisible
            }
        }
        val navBarVisible by remember {
            computedStateOf {
                checkCurrentlyInRootOrNavigatingBackToRoot(navBackStack, navEventState) &&
                    systemBarsController.isSystemBarsVisible
            }
        }
        NavigationBackHandler(
            state = navEventState,
            isBackEnabled = currentScene.previousEntries.isNotEmpty(),
            onBackCompleted = {
                repeat(navEntries.size - currentScene.previousEntries.size) {
                    navBackStack.removeLastOrNull()
                }
            },
        )
        Box(modifier = modifier.then(transitionModifier)) {
            CompositionLocalProvider(
                LocalNavResultStore provides navResultStore,
                LocalRootNavMenuController provides navMenuController,
                LocalNavSharedTransitionScope provides this@SharedTransitionScope,
            ) {
                NavDisplay(
                    sceneState = sceneState,
                    navigationEventState = navEventState,
                    modifier = Modifier.matchParentSize(),
                    transitionSpec = {
                        ContentTransform(
                            targetContentEnter = fadeIn(slowAnimationSpec()),
                            initialContentExit = fadeOut(slowAnimationSpec()),
                            sizeTransform = null,
                        )
                    },
                    popTransitionSpec = {
                        ContentTransform(
                            targetContentEnter = fadeIn(slowAnimationSpec()),
                            initialContentExit = fadeOut(slowAnimationSpec()),
                            sizeTransform = null,
                        )
                    },
                    predictivePopTransitionSpec = {
                        ContentTransform(
                            targetContentEnter = fadeIn(slowAnimationSpec()),
                            initialContentExit = fadeOut(slowAnimationSpec()),
                            sizeTransform = null,
                        )
                    },
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(),
            ) {
                DefaultAnimatedVisibility(navMenuVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dimens.navBarHeight)
                            .solidColorBackground(colorScheme.background.withLowTransparency()),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        for (route in rootRoutes) {
                            val routeSelected by remember {
                                computedStateOf { route == navBackStack.lastOrNull() }
                            }
                            NavMenuItem(
                                route = route,
                                selected = routeSelected,
                                onClick = {
                                    if (routeSelected) {
                                        navMenuController.dispatchOnClick(route)
                                    } else {
                                        if (route == initialRoute) {
                                            navBackStack.clear()
                                        } else {
                                            val iterator = navBackStack.iterator()
                                            while (iterator.hasNext()) {
                                                if (iterator.next() == route) {
                                                    iterator.remove()
                                                }
                                            }
                                        }
                                        navBackStack.add(route)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(1F),
                            )
                        }
                    }
                }
                DefaultAnimatedVisibility(navBarVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                            .verticalGradientBackground(
                                topColor = colorScheme.background.withLowTransparency(),
                                bottomColor = colorScheme.background,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavMenuItem(
    route: RootNavRoute,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onClick by rememberUpdatedState(onClick)
    val coroutineScope = rememberCoroutineScope()
    val hintPositionProvider = remember { NavMenuHintPositionProvider() }
    val interactionSource = remember { MutableInteractionSource() }
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val dimens = LocalDimens.current
    val backgroundColor by animateColorAsState(
        targetValue =
            if (selected) {
                colorScheme.primary
            } else {
                Color.Transparent
            },
        animationSpec = fastAnimationSpec(),
    )
    var hintVisible by remember { mutableStateOf(false) }
    val hintAlpha by animateFloatAsState(
        targetValue = if (hintVisible) 1F else 0F,
        animationSpec = fastAnimationSpec(),
    )
    val hintInComposition by remember { computedStateOf { hintVisible || hintAlpha > 0F } }
    var hideHintJob by remember { mutableStateOf<Job?>(null) }
    val title = stringResource(route.titleRes)
    val view = LocalView.current
    Box(
        modifier = modifier
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = title
                onLongClick {
                    hideHintJob?.cancel()
                    coroutineScope.launch {
                        hintVisible = true
                    }
                    true
                }
                onClick {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    coroutineScope.launch {
                        onClick()
                    }
                    true
                }
            }
            .pointerInput(Unit) {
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
                            hintVisible = false
                        }
                    },
                    onLongPress = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        hideHintJob?.cancel()
                        coroutineScope.launch {
                            hintVisible = true
                        }
                    },
                    onTap = {
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        coroutineScope.launch {
                            onClick()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(
                    start = 3.dp,
                    end = 3.dp,
                )
                .clipCutCircle()
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(),
                ),
        )
        Box(
            modifier = Modifier.wrapContentSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (hintInComposition) {
                Popup(
                    popupPositionProvider = hintPositionProvider,
                    onDismissRequest = {
                        hintVisible = false
                    },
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
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = hintAlpha
                            }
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
                                text = title,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 16.sp,
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(
                        width = dimens.navBarIndicatorWidth,
                        height = dimens.navBarIndicatorHeight,
                    )
                    .clip(CircleShape)
                    .drawBehind {
                        drawRect(color = backgroundColor)
                    },
            )
            DefaultAnimatedVisibility(
                visible = selected,
                animationSpec = fastAnimationSpec(),
            ) {
                Icon(
                    painter = painterResource(route.selectedIconRes),
                    contentDescription = stringResource(route.titleRes),
                    tint = colorScheme.onPrimary,
                )
            }
            DefaultAnimatedVisibility(
                visible = !selected,
                animationSpec = fastAnimationSpec(),
            ) {
                Icon(
                    painter = painterResource(route.unselectedIconRes),
                    contentDescription = stringResource(route.titleRes),
                    tint = colorScheme.onBackground,
                )
            }
        }
    }
}

@Immutable
private class NavMenuHintPositionProvider: PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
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

    override fun equals(other: Any?): Boolean =
        other === this || other is NavMenuHintPositionProvider

    override fun hashCode(): Int =
        1

    override fun toString(): String =
        "NavMenuHintPositionProvider"
}

private class ViewModelStoreViewModel: ViewModel() {

    fun getOrCreateViewModelStore(key: Any): ViewModelStore =
        viewModelStores.getOrPut(key) { ViewModelStore() }

    fun clearViewModelStore(key: Any) {
        viewModelStores.remove(key)?.clear()
    }

    override fun onCleared() {
        for ([_, viewModelStore] in viewModelStores) {
            viewModelStore.clear()
        }
    }

    private val viewModelStores: MutableMap<Any, ViewModelStore> = LinkedHashMap()
}

@Immutable
private class NavRouteScene(
    val entry: NavEntry<NavRoute>,
    override val previousEntries: List<NavEntry<NavRoute>>,
): Scene<NavRoute> {

    override val key: Any = entry.contentKey

    override val entries: List<NavEntry<NavRoute>> = listOf(entry)

    override val content: @Composable (() -> Unit) = { entry.Content() }

    override fun equals(other: Any?): Boolean =
        when {
            other === this -> true
            other is NavRouteScene -> other.entry == this.entry && other.previousEntries == this.previousEntries
            else -> false
        }

    override fun hashCode(): Int {
        var result = 17
        result = 31 * result + entry.hashCode()
        result = 31 * result + previousEntries.hashCode()
        return result
    }

    override fun toString(): String =
        "NavRouteScene(entry=$entry, previousEntries=$previousEntries)"
}

@Immutable
private class NavRouteSceneStrategy: SceneStrategy<NavRoute> {

    override fun SceneStrategyScope<NavRoute>.calculateScene(
        entries: List<NavEntry<NavRoute>>,
    ): Scene<NavRoute> =
        NavRouteScene(
            entry = entries.last(),
            previousEntries = entries.fastDropLast(),
        )

    override fun equals(other: Any?): Boolean =
        other === this || other is NavRouteSceneStrategy

    override fun hashCode(): Int =
        1

    override fun toString(): String =
        "NavRouteSceneStrategy"
}

@Composable
private fun rememberRootNavMenuController(): RootNavMenuControllerImpl =
    rememberSaveable(saver = RootNavMenuControllerImplSaver) { RootNavMenuControllerImpl() }

private class RootNavMenuControllerImpl: RootNavMenuController {

    override var isNavMenuVisible: Boolean by mutableStateOf(true)

    override fun showNavMenu() {
        isNavMenuVisible = true
    }

    override fun hideNavMenu() {
        isNavMenuVisible = false
    }

    override fun setOnClickListener(
        route: RootNavRoute,
        onClick: () -> Unit,
    ) {
        listeners[route] = onClick
    }

    override fun clearOnClickListener(route: RootNavRoute) {
        listeners.remove(route)
    }

    fun dispatchOnClick(route: RootNavRoute) {
        listeners[route]?.invoke()
    }

    private val listeners: MutableMap<RootNavRoute, () -> Unit> = LinkedHashMap()
}

@Parcelize
private data class RootNavMenuConfig(val isNavMenuVisible: Boolean): Parcelable

private object RootNavMenuControllerImplSaver: Saver<RootNavMenuControllerImpl, RootNavMenuConfig> {

    override fun SaverScope.save(value: RootNavMenuControllerImpl): RootNavMenuConfig =
        RootNavMenuConfig(isNavMenuVisible = value.isNavMenuVisible)

    override fun restore(value: RootNavMenuConfig): RootNavMenuControllerImpl {
        val controller = RootNavMenuControllerImpl()
        controller.isNavMenuVisible = value.isNavMenuVisible
        return controller
    }
}

private fun checkCurrentlyInRootOrNavigatingBackToRoot(
    navBackStack: SnapshotStateList<NavRoute>,
    navEventState: NavigationEventState<SceneInfo<NavRoute>>,
): Boolean {
    val navBackStack = navBackStack.toList()
    val navBackStackSize = navBackStack.size
    return navBackStackSize > 1 && navBackStack[navBackStackSize - 2] is RootNavRoute &&
        navEventState.transitionState is NavigationEventTransitionState.InProgress ||
        navBackStackSize > 0 && navBackStack[navBackStackSize - 1] is RootNavRoute
}

private fun <T> List<T>.fastDropLast(): List<T> {
    val source = this // Assume RandomAccess
    val sourceSize = source.size
    val resultSize = when (sourceSize) {
        0, 1 -> return emptyList()
        2 -> return listOf(source[0])
        else -> sourceSize - 1
    }
    val result = ArrayList<T>(resultSize)
    for (index in 0..<resultSize) {
        result.add(source[index])
    }
    return result
}
