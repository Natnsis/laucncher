package dev.nati.launcher.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.nati.launcher.data.AmbientMode
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.data.ThemeId
import dev.nati.launcher.ui.ambient.AmbientScreen
import dev.nati.launcher.ui.components.AppMenuSheet
import dev.nati.launcher.ui.components.EditSlotSheet
import dev.nati.launcher.ui.components.HomeMenuChoice
import dev.nati.launcher.ui.components.HomeMenuSheet
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.LocalReduceMotion
import dev.nati.launcher.ui.components.OverlayColors
import dev.nati.launcher.ui.components.ReferenceScale
import dev.nati.launcher.system.SystemActions
import dev.nati.launcher.ui.components.SearchOverlay
import dev.nati.launcher.ui.components.rememberReduceMotion
import dev.nati.launcher.ui.dial.DialDrawer
import dev.nati.launcher.ui.dial.DialHome
import dev.nati.launcher.ui.mist.MistDrawer
import dev.nati.launcher.ui.mist.MistHome
import dev.nati.launcher.ui.monolith.MonolithDrawer
import dev.nati.launcher.ui.monolith.MonolithHome
import dev.nati.launcher.ui.settings.SettingsScreen
import dev.nati.launcher.ui.settings.SettingsSection
import dev.nati.launcher.ui.theme.DialTokens
import dev.nati.launcher.ui.theme.MistTokens
import dev.nati.launcher.ui.theme.MonolithTokens
import kotlinx.coroutines.delay

@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    val settings by vm.settings.collectAsState()
    val reduceMotion = rememberReduceMotion()
    CompositionLocalProvider(LocalLauncher provides vm, LocalReduceMotion provides reduceMotion) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            LauncherScaffold(vm, settings)
        }
    }
}

@Composable
private fun LauncherScaffold(vm: LauncherViewModel, settings: LauncherSettings) {
    val context = LocalContext.current
    val view = LocalView.current
    val theme = settings.theme
    val reduceMotion = LocalReduceMotion.current
    var settingsSection by remember { mutableStateOf<SettingsSection?>(null) }
    // homeGestures' pointerInput(Unit) outlives recompositions; read settings through State.
    val current by rememberUpdatedState(settings)

    // Monolith's top is a pale sky, so it wants dark status-bar icons; everything else is dark.
    val lightBars = theme == ThemeId.MONOLITH && !vm.drawerOpen && !vm.searchOpen && !vm.settingsOpen && !vm.ambientVisible
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = false
        }
    }

    val drawerProgress by animateFloatAsState(
        if (vm.drawerOpen) 1f else 0f,
        if (reduceMotion) tween(0) else tween(if (vm.drawerOpen) 280 else 220, easing = FastOutSlowInEasing),
        label = "drawer",
    )
    val returnAnim = remember { Animatable(1f) }
    LaunchedEffect(vm.returns) {
        if (vm.returns > 1 && !reduceMotion) {
            returnAnim.snapTo(0f)
            returnAnim.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        }
    }

    // Ambient idle overlay: after 30 s with no touches on a bare home screen.
    LaunchedEffect(settings.ambient, vm.lastInteraction, vm.drawerOpen, vm.searchOpen, vm.settingsOpen, vm.visible) {
        if (settings.ambient != AmbientMode.IDLE || !vm.visible) return@LaunchedEffect
        if (vm.drawerOpen || vm.searchOpen || vm.settingsOpen) return@LaunchedEffect
        delay(30_000)
        vm.ambientVisible = true
    }

    val baseBg = when {
        settings.useSystemWallpaper && theme != ThemeId.DIAL -> Color.Transparent
        theme == ThemeId.MONOLITH -> MonolithTokens.bgBottom
        theme == ThemeId.MIST -> MistTokens.bg
        else -> DialTokens.bg
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(baseBg)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        vm.touch()
                    }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = (1f - 0.04f * drawerProgress) * (0.94f + 0.06f * returnAnim.value)
                    scaleX = s
                    scaleY = s
                    alpha = (1f - drawerProgress) * returnAnim.value
                }
                // Every new touch starts as "not on the wheel"; the dial claims it in the Main pass after this.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        vm.wheelTouched = false
                    }
                }
                .homeGestures(
                    onSwipeUp = { if (!vm.wheelTouched) vm.perform(current.swipeUp, context) },
                    onSwipeDown = { if (!vm.wheelTouched) vm.perform(current.swipeDown, context) },
                    onDoubleTap = { vm.perform(current.doubleTap, context) },
                    onLongPress = { vm.homeMenuOpen = true },
                ),
        ) {
            ReferenceScale {
                when (theme) {
                    ThemeId.MONOLITH -> MonolithHome(settings)
                    ThemeId.MIST -> MistHome(settings)
                    ThemeId.DIAL -> DialHome(settings)
                }
            }
        }

        AnimatedVisibility(
            visible = vm.drawerOpen,
            enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { (it * 0.12f).toInt() } +
                fadeIn(tween(280, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { (it * 0.12f).toInt() } +
                fadeOut(tween(220, easing = FastOutSlowInEasing)),
        ) {
            ReferenceScale {
                when (theme) {
                    ThemeId.MONOLITH -> MonolithDrawer(onClose = { vm.drawerOpen = false })
                    ThemeId.MIST -> MistDrawer(onClose = { vm.drawerOpen = false })
                    ThemeId.DIAL -> DialDrawer(onClose = { vm.drawerOpen = false })
                }
            }
        }

        AnimatedVisibility(
            visible = vm.searchOpen,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 16 },
            exit = fadeOut(tween(160)),
        ) {
            SearchOverlay(overlayColors(theme), onClose = { vm.searchOpen = false })
        }

        AnimatedVisibility(visible = vm.settingsOpen, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
            SettingsScreen(initialSection = settingsSection, onClose = { vm.settingsOpen = false; settingsSection = null })
        }

        AnimatedVisibility(visible = vm.ambientVisible, enter = fadeIn(tween(600)), exit = fadeOut(tween(200))) {
            ReferenceScale { AmbientScreen(settings, modifier = Modifier.fillMaxSize()) }
        }

        // Locking fades the screen to black first, like the reference video, then locks.
        val lockFade = remember { Animatable(0f) }
        LaunchedEffect(vm.lockRequests) {
            if (vm.lockRequests == 0) return@LaunchedEffect
            if (!SystemActions.isLockServiceEnabled()) { SystemActions.lockScreen(context); return@LaunchedEffect }
            lockFade.animateTo(1f, tween(if (reduceMotion) 0 else 380, easing = FastOutSlowInEasing))
            delay(60)
            SystemActions.lockScreen(context)
        }
        LaunchedEffect(vm.returns) { lockFade.snapTo(0f) }
        if (lockFade.value > 0f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = lockFade.value }.background(Color.Black))
        }

        vm.editSlot?.let { EditSlotSheet(it, onDismiss = { vm.editSlot = null }) }
        vm.appMenu?.let { AppMenuSheet(it, showCategories = theme == ThemeId.MONOLITH, onDismiss = { vm.appMenu = null }) }
        if (vm.homeMenuOpen) {
            HomeMenuSheet(
                onChoice = { choice ->
                    vm.homeMenuOpen = false
                    settingsSection = when (choice) {
                        HomeMenuChoice.WALLPAPER -> SettingsSection.IMAGES
                        HomeMenuChoice.THEME -> SettingsSection.THEME
                        HomeMenuChoice.SETTINGS -> null
                    }
                    vm.settingsOpen = true
                },
                onDismiss = { vm.homeMenuOpen = false },
            )
        }
    }

    // Later handlers win: settings → search → drawer → (activity callback: nothing).
    BackHandler(vm.drawerOpen) { vm.drawerOpen = false }
    BackHandler(vm.searchOpen) { vm.searchOpen = false }
    BackHandler(vm.settingsOpen) { vm.settingsOpen = false }
    BackHandler(vm.ambientVisible) { vm.ambientVisible = false }
}

fun overlayColors(theme: ThemeId) = when (theme) {
    ThemeId.MONOLITH -> OverlayColors(bg = MonolithTokens.drawerBg.copy(alpha = 0.98f), fg = Color.White, field = Color.White, fieldText = Color(0xFF222222))
    ThemeId.MIST -> OverlayColors(bg = MistTokens.drawerBg.copy(alpha = 0.98f), fg = Color.White, field = Color.White, fieldText = Color(0xFF222222))
    ThemeId.DIAL -> OverlayColors(
        bg = DialTokens.bg, fg = DialTokens.peach, field = DialTokens.searchBg, fieldText = DialTokens.peachDeep,
        disc = DialTokens.peach, glyph = DialTokens.peachDeep,
    )
}

/** Swipe up / down, double-tap and long-press on empty home space. Children that consume events win. */
private fun Modifier.homeGestures(
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
): Modifier = this
    .pointerInput(Unit) {
        val threshold = 64.dp.toPx()
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onVerticalDrag = { _, dy -> total += dy },
            onDragEnd = {
                if (total < -threshold) onSwipeUp() else if (total > threshold) onSwipeDown()
            },
        )
    }
    .pointerInput(Unit) {
        detectTapGestures(onDoubleTap = { onDoubleTap() }, onLongPress = { onLongPress() })
    }
