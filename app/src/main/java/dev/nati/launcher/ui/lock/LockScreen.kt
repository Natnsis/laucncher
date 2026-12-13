package dev.nati.launcher.ui.lock

import android.app.AlarmManager
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.container
import dev.nati.launcher.data.ClockStyle
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.system.FingerprintSensor
import dev.nati.launcher.ui.components.ClockFace
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.NativeAppIcon
import dev.nati.launcher.ui.components.WeatherGlyph
import dev.nati.launcher.ui.components.monthName
import dev.nati.launcher.ui.components.weekdayName
import dev.nati.launcher.ui.dial.DialWallpaper
import dev.nati.launcher.ui.dial.centerAtY
import dev.nati.launcher.ui.theme.DialTokens
import dev.nati.launcher.ui.theme.Fonts
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

// Vertical centres as fractions of the screen height; the top block and the media / weather rows also move
// out of the way of the camera cutout and the fingerprint sensor.
private const val LOCK_ICON = 0.07f
private const val DATE = 0.112f
private const val CLOCK = 0.275f
private const val NOTICE_TEXT = 0.455f
private const val WIDGETS = 0.522f
private const val NOTICE_ICONS = 0.596f
private const val WEATHER = 0.68f
private const val MEDIA = 0.772f
private const val SHORTCUTS = 0.868f

/** How much larger than on home each face is drawn here; Tall is also stretched for its poster look. */
private fun lockScale(style: ClockStyle) = when (style) {
    ClockStyle.DIAL -> 1.3f
    ClockStyle.ROUNDED -> 1.22f
    ClockStyle.STACKED -> 1.3f
    ClockStyle.TALL -> 1.25f
}

/**
 * The phone's lock screen in the launcher's theme and clock face. Swiping up calls [onUnlock], which goes straight
 * to the system's PIN check (or unlocks, with no PIN); a touch on the fingerprint mark calls [onFingerprint].
 */
@Composable
fun LockScreen(settings: LauncherSettings, onUnlock: () -> Unit, onFingerprint: () -> Unit, onCamera: () -> Unit) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val ink = DialTokens.peach
    val scope = rememberCoroutineScope()
    val lift = remember { Animatable(0f) }
    val density = LocalDensity.current
    val unlockAt = with(density) { 110.dp.toPx() }

    val context = LocalContext.current
    val sensor = remember { FingerprintSensor.locate(context) }
    // A punch-hole or notch pushes the top block down so nothing sits under the camera.
    val cutoutTop = with(density) { WindowInsets.displayCutout.getTop(this).toDp() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(DialTokens.bg)
            .pointerInput(Unit) {
                // Drag up: the content follows the finger; far enough and the system check takes over.
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (-lift.value > unlockAt) onUnlock()
                        scope.launch { lift.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 300f)) }
                    },
                    onDragCancel = { scope.launch { lift.animateTo(0f) } },
                ) { change, dy ->
                    change.consume()
                    scope.launch { lift.snapTo((lift.value + dy).coerceAtMost(0f)) }
                }
            },
    ) {
        val h = maxHeight
        val topShift = (cutoutTop + 22.dp - h * LOCK_ICON).coerceAtLeast(0.dp)
        // If the sensor sits high, the music pill and weather move above it instead of under the finger.
        val sensorTop = sensor?.let { with(density) { (it.y - it.radius).toDp() } - 40.dp } ?: h
        val mediaY = minOf(h * MEDIA, sensorTop)
        val weatherY = minOf(h * WEATHER, mediaY - 92.dp)
        DialWallpaper(settings.wallpaper)
        val progress = (-lift.value / (unlockAt * 1.6f)).coerceIn(0f, 1f)
        Box(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (lift.value * 0.6f).roundToInt()) }
                .graphicsLayer { alpha = 1f - progress * 0.8f },
        ) {
            Icon(
                Icons.Rounded.Lock, null, tint = ink,
                modifier = Modifier.align(Alignment.TopCenter).centerAtY(h * LOCK_ICON + topShift).size(22.dp),
            )
            Text(
                "${now.weekdayName()}, ${now.monthName()} ${now.dayOfMonth}",
                style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = ink),
                modifier = Modifier.align(Alignment.TopCenter).centerAtY(h * DATE + topShift),
            )
            val use24 = settings.uses24h(true)
            val hour = if (use24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
            val tall = settings.clockStyle == ClockStyle.TALL
            ClockFace(
                settings.clockStyle, hour, now.minute,
                color = ink.copy(alpha = if (tall) 0.62f else 0.9f),
                accent = DialTokens.peachDim,
                scale = lockScale(settings.clockStyle),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .centerAtY(h * CLOCK + topShift)
                    .graphicsLayer { if (tall) scaleY = 1.25f },
            )
            Notices(Modifier.align(Alignment.TopCenter), h)
            Widgets(settings, Modifier.align(Alignment.TopCenter).centerAtY(h * WIDGETS))
            WeatherBlock(Modifier.align(Alignment.TopStart).centerAtY(weatherY).padding(horizontal = 28.dp).fillMaxWidth())
            MediaPill(Modifier.align(Alignment.TopCenter).centerAtY(mediaY))

            // Bottom row: torch and camera in the corners. The fingerprint mark goes wherever this phone's
            // under-display sensor really is, and only if it has one.
            Shortcut(torchIcon(), Modifier.align(Alignment.TopStart).centerAtY(h * SHORTCUTS).padding(start = 32.dp), ::toggleTorch.withContext())
            Shortcut(Icons.Rounded.PhotoCamera, Modifier.align(Alignment.TopEnd).centerAtY(h * SHORTCUTS).padding(end = 32.dp), onCamera)
            sensor?.let { spot ->
                val d = with(density) { (spot.radius * 2).toDp().coerceAtLeast(56.dp) }
                Box(
                    Modifier
                        .offset { IntOffset((spot.x - d.toPx() / 2).roundToInt(), (spot.y - d.toPx() / 2).roundToInt()) }
                        .size(d)
                        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); onFingerprint() } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Fingerprint, null, tint = ink.copy(alpha = 0.55f), modifier = Modifier.size(d * 0.7f))
                }
            }
        }
    }
}

@Composable
private fun Notices(modifier: Modifier, h: Dp) {
    val ctx = LocalContext.current
    val pending by ctx.container.notifications.pending.collectAsState()
    if (pending.isEmpty()) return
    val ink = DialTokens.peach
    val total = pending.sumOf { it.count }
    Box(modifier.fillMaxWidth()) {
        Row(Modifier.align(Alignment.TopCenter).centerAtY(h * NOTICE_TEXT), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(ink))
            Spacer(Modifier.width(8.dp))
            Text(
                if (total == 1) "1 notification" else "$total notifications",
                style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = ink),
            )
        }
        Row(
            Modifier.align(Alignment.TopCenter).centerAtY(h * NOTICE_ICONS),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            pending.forEach { n ->
                val glyph = n.glyph ?: return@forEach
                val img = remember(glyph) { glyph.asImageBitmap() }
                Image(img, null, colorFilter = ColorFilter.tint(ink), modifier = Modifier.size(19.dp))
            }
        }
    }
}

/** Three glass tiles: battery ring, next alarm, next sunrise / sunset. */
@Composable
private fun Widgets(settings: LauncherSettings, modifier: Modifier) {
    val vm = LocalLauncher.current
    val ctx = LocalContext.current
    val battery by vm.battery.collectAsState()
    val weather by vm.weather.collectAsState()
    val now by vm.now.collectAsState()
    val ink = DialTokens.peach
    val use24 = settings.uses24h(true)
    val alarm = remember(vm.returns, now) {
        ctx.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime
            ?.let { LocalTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Tile {
            Canvas(Modifier.size(46.dp)) {
                val stroke = 4.dp.toPx()
                val inset = stroke / 2
                val arc = Size(size.width - stroke, size.height - stroke)
                drawArc(ink.copy(alpha = 0.2f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
                drawArc(ink, -90f, 360f * battery.level / 100f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (battery.charging) Icon(Icons.Rounded.Bolt, null, tint = ink, modifier = Modifier.size(11.dp))
                Text("${battery.level}", style = tileText(ink, 12.sp))
            }
        }
        if (alarm != null) Tile(Icons.Rounded.Alarm, alarm.format(use24), if (use24) "" else if (alarm.hour < 12) "AM" else "PM")
        val w = weather
        if (w != null && w.sunrise.isNotEmpty()) {
            val rise = runCatching { LocalTime.parse(w.sunrise) }.getOrNull()
            val set = runCatching { LocalTime.parse(w.sunset) }.getOrNull()
            val t = now.toLocalTime()
            val next = if (set != null && rise != null && t.isAfter(rise) && t.isBefore(set)) set else rise
            if (next != null) Tile(Icons.Rounded.WbTwilight, next.format(use24), if (use24) "" else if (next.hour < 12) "AM" else "PM")
        }
    }
}

private fun LocalTime.format(use24: Boolean): String =
    if (use24) "%02d:%02d".format(hour, minute) else "%d:%02d".format((hour % 12).let { if (it == 0) 12 else it }, minute)

private fun tileText(color: Color, size: androidx.compose.ui.unit.TextUnit) =
    TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.SemiBold, fontSize = size, color = color)

@Composable
private fun Tile(icon: ImageVector, value: String, suffix: String) {
    val ink = DialTokens.peach
    Tile {
        Icon(icon, null, tint = ink, modifier = Modifier.size(16.dp))
        Text(value, style = tileText(ink, 15.sp))
        if (suffix.isNotEmpty()) Text(suffix, style = tileText(ink.copy(alpha = 0.7f), 9.sp))
    }
}

@Composable
private fun Tile(content: @Composable () -> Unit) {
    Column(
        Modifier
            .size(70.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(DialTokens.peach.copy(alpha = 0.14f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { content() }
}

@Composable
private fun WeatherBlock(modifier: Modifier) {
    val vm = LocalLauncher.current
    val w by vm.weather.collectAsState()
    val weather = w ?: return
    val ink = DialTokens.peach
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("${weather.tempC.roundToInt()}°", style = tileText(ink, 30.sp))
            Text(weather.condition, style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = ink))
            if (weather.city.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Place, null, tint = ink.copy(alpha = 0.8f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(weather.city, style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 12.sp, color = ink.copy(alpha = 0.8f)))
            }
        }
        WeatherGlyph(weather.code, weather.isDay, size = 52.dp)
    }
}

@Composable
private fun MediaPill(modifier: Modifier) {
    val vm = LocalLauncher.current
    val media by vm.media.collectAsState()
    if (!media.active || media.title.isEmpty()) return
    val ink = DialTokens.peach
    val apps by vm.apps.collectAsState()
    Row(
        modifier
            .width(300.dp)
            .height(64.dp)
            .clip(CircleShape)
            .background(DialTokens.peachDim.copy(alpha = 0.38f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val art = media.art
        val artImage = remember(art) { art?.asImageBitmap() }
        Box(Modifier.size(44.dp).clip(CircleShape).background(DialTokens.toneDark), contentAlignment = Alignment.Center) {
            if (artImage != null) {
                Image(artImage, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                apps.firstOrNull { it.packageName == media.packageName }?.let { NativeAppIcon(it, 40.dp) }
            }
        }
        Text(
            media.title,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = ink),
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp).basicMarquee(),
        )
        MediaButton(Icons.Rounded.SkipPrevious) { vm.previousTrack() }
        MediaButton(if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) { vm.playPause() }
        MediaButton(Icons.Rounded.SkipNext) { vm.nextTrack() }
    }
}

@Composable
private fun MediaButton(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = DialTokens.peach, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun Shortcut(icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(DialTokens.peach.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = DialTokens.peach, modifier = Modifier.size(24.dp))
    }
}

// Torch: no permission needed; the state lives here for the life of the lock screen.
private var torchOn by mutableStateOf(false)

private fun torchIcon() = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff

private fun toggleTorch(context: Context) {
    val cm = context.getSystemService(CameraManager::class.java) ?: return
    val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return
    runCatching { cm.setTorchMode(id, !torchOn) }.onSuccess { torchOn = !torchOn }
}

@Composable
private fun ((Context) -> Unit).withContext(): () -> Unit {
    val ctx = LocalContext.current
    return { this(ctx) }
}
