package dev.nati.launcher.ui.components

import android.graphics.Rect
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.nati.launcher.data.AppEntry
import dev.nati.launcher.ui.LauncherViewModel
import java.time.LocalDateTime

/** Width of the phone in the reference videos; every themed screen is laid out in these units. */
const val REFERENCE_WIDTH_DP = 411f

/**
 * Rescales dp/sp so the screen is always [REFERENCE_WIDTH_DP] wide. Every element keeps the same size
 * relative to the screen as in the reference videos, on any phone and regardless of the system font size.
 */
@Composable
fun ReferenceScale(content: @Composable () -> Unit) {
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val density = LocalDensity.current
    val factor = config.screenWidthDp / REFERENCE_WIDTH_DP
    val scaled = remember(density.density, factor) { androidx.compose.ui.unit.Density(density.density * factor, fontScale = 1f) }
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides scaled, content = content)
}

val LocalLauncher = staticCompositionLocalOf<LauncherViewModel> { error("LauncherViewModel not provided") }

/** True when the system "Remove animations" setting is on: snap instead of animate, stop particles. */
val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Loads the app's monochrome glyph off the main thread; null until ready. */
@Composable
fun rememberAppIcon(app: AppEntry, size: Dp): ImageBitmap? {
    val vm = LocalLauncher.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceIn(48, 192)
    val icon by produceState(vm.icons.cached(app, px), app.key, px, vm.settings.value.iconPack) {
        value = vm.icons.icon(app, px)
    }
    return icon
}

/** The app's own coloured icon; a faint disc stands in while it loads. */
@Composable
fun NativeAppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val vm = LocalLauncher.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceIn(48, 288)
    val icon by produceState(vm.icons.cachedNative(app, px), app.key, px, vm.settings.value.iconPack) {
        value = vm.icons.nativeIcon(app, px)
    }
    val bmp = icon
    if (bmp != null) Image(bitmap = bmp, contentDescription = null, modifier = modifier.size(size))
    else Box(modifier.size(size).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
}

/** Monochrome glyph tinted at draw time; a 50%-alpha disc stands in while the bitmap loads. */
@Composable
fun AppGlyph(app: AppEntry, size: Dp, tint: Color, modifier: Modifier = Modifier) {
    val vm = LocalLauncher.current
    // Lists and sheets show the app's own icon unless themed icons are on (native art needs more room).
    if (!vm.settings.collectAsState().value.themedIcons) {
        NativeAppIcon(app, size * 1.35f, modifier)
        return
    }
    val icon = rememberAppIcon(app, size)
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            modifier = modifier.size(size),
        )
    } else {
        Box(modifier.size(size).clip(CircleShape).background(tint.copy(alpha = 0.5f)))
    }
}

/**
 * A launchable app: glyph (optionally on a [disc] background), optional label, press scale 0.9,
 * scale-up launch animation from its window bounds, long-press for the app menu or slot editor.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconButton(
    app: AppEntry,
    glyphSize: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    disc: Color? = null,
    discSize: Dp = glyphSize,
    label: String? = null,
    labelStyle: TextStyle = TextStyle.Default,
    labelGap: Dp = 4.dp,
    labelWidth: Dp? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val vm = LocalLauncher.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.9f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "press",
    )
    val bounds = remember { Rect() }
    Column(
        modifier = modifier
            .semantics { contentDescription = app.label }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { vm.launch(app, Rect(bounds), view) },
                onLongClick = onLongClick ?: { vm.appMenu = app },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        val native = !vm.settings.collectAsState().value.themedIcons
        Box(
            Modifier
                .size(if (disc != null || native) discSize else glyphSize)
                .scale(scale)
                .onGloballyPositioned {
                    val r = it.boundsInWindow()
                    bounds.set(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
                }
                .then(if (disc != null && !native) Modifier.clip(CircleShape).background(disc) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (native) NativeAppIcon(app, if (disc != null) discSize else glyphSize * 1.35f) else AppGlyph(app, glyphSize, tint)
        }
        if (label != null) {
            Spacer(Modifier.height(labelGap))
            Text(
                label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = if (labelWidth != null) Modifier.width(labelWidth) else Modifier,
            )
        }
    }
}

/** An empty dock/orbit slot: long-press to assign. Invisible except for a faint ring. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmptySlot(size: Dp, tint: Color, onAssign: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .semantics { contentDescription = "Empty slot, long-press to assign" }
            .combinedClickable(onClick = onAssign, onLongClick = onAssign),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size * 0.3f).clip(CircleShape).background(tint.copy(alpha = 0.18f)))
    }
}

// ---- text helpers ----

fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Morning"
    in 12..16 -> "Afternoon"
    in 17..20 -> "Evening"
    else -> "Night"
}

fun ordinal(day: Int): String {
    val suffix = if (day in 11..13) "th" else when (day % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$day$suffix"
}

fun LocalDateTime.weekdayName(): String = dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
fun LocalDateTime.weekdayShort(): String = dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
fun LocalDateTime.monthName(): String = month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
fun LocalDateTime.monthShort(): String = month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())

/** "04:10" (12h without marker) or "16:10". */
fun LocalDateTime.clock(use24h: Boolean): String {
    val h = if (use24h) hour else (hour % 12).let { if (it == 0) 12 else it }
    return "%02d:%02d".format(h, minute)
}

fun LocalDateTime.amPm(): String = if (hour < 12) "AM" else "PM"

fun season(now: LocalDateTime, southern: Boolean): String {
    val north = when (now.monthValue) {
        12, 1, 2 -> "Winter"
        3, 4, 5 -> "Spring"
        6, 7, 8 -> "Summer"
        else -> "Autumn"
    }
    if (!southern) return north
    return when (north) { "Winter" -> "Summer"; "Summer" -> "Winter"; "Spring" -> "Autumn"; else -> "Spring" }
}

fun formatTemp(tempC: Double, fahrenheit: Boolean): String =
    if (fahrenheit) "${(tempC * 9 / 5 + 32).toInt()}°F" else "${Math.round(tempC)}°C"

fun formatTempShort(tempC: Double, fahrenheit: Boolean): String =
    if (fahrenheit) "${(tempC * 9 / 5 + 32).toInt()}°" else "${Math.round(tempC)}°"

fun Offset.angleDegrees(): Float = Math.toDegrees(kotlin.math.atan2(y.toDouble(), x.toDouble())).toFloat()
