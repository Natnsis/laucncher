package dev.nati.launcher.ui.ambient

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.data.ThemeId
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.LocalReduceMotion
import dev.nati.launcher.ui.components.ParticleLayer
import dev.nati.launcher.ui.components.clock
import dev.nati.launcher.ui.components.greetingFor
import dev.nati.launcher.ui.components.monthName
import dev.nati.launcher.ui.components.monthShort
import dev.nati.launcher.ui.components.weekdayShort
import dev.nati.launcher.ui.theme.DialTokens
import dev.nati.launcher.ui.theme.Fonts
import dev.nati.launcher.ui.theme.MistTokens
import kotlin.math.cos
import kotlin.math.sin

/** In-launcher stand-in for the AOD frames [B1] / [C4]; also hosted by the screensaver. Tap to dismiss. */
@Composable
fun AmbientScreen(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val vm = LocalLauncher.current
    Box(modifier.clickable(indication = null, interactionSource = null) { vm.ambientVisible = false }) {
        when (settings.theme) {
            ThemeId.DIAL -> DialAmbient(settings)
            ThemeId.MIST -> MistAmbient(settings)
            ThemeId.MONOLITH -> MonolithAmbient(settings)
        }
    }
}

@Composable
private fun MistAmbient(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val battery by vm.battery.collectAsState()
    val media by vm.media.collectAsState()
    val reduceMotion = LocalReduceMotion.current
    val poppins = TextStyle(fontFamily = Fonts.Poppins, color = Color.White)
    Box(Modifier.fillMaxSize().background(MistTokens.ambientBg)) {
        ParticleLayer(running = !reduceMotion)
        Column(Modifier.statusBarsPadding().padding(top = 80.dp, start = 40.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BatteryFull, null, tint = Color.White, modifier = Modifier.size(12.dp).rotate(90f))
                Spacer(Modifier.width(4.dp))
                Text("${battery.level}%  ·", style = poppins.copy(fontSize = 7.sp))
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Shield, null, tint = Color.White, modifier = Modifier.size(9.dp))
            }
            if (media.title.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(media.title, style = poppins.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium))
                        Text(media.artist, style = poppins.copy(fontSize = 8.sp, color = Color.White.copy(alpha = 0.6f)))
                    }
                    Spacer(Modifier.width(16.dp))
                    Icon(if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp).clickable { vm.playPause() })
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(16.dp).clickable { vm.nextTrack() })
                }
            }
        }
        // Vertical text bottom-left, reading bottom → top.
        Row(
            Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 36.dp, bottom = 60.dp).verticalUp(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(now.clock(settings.uses24h(false)), style = poppins.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.width(16.dp))
            Text(
                "${now.weekdayShort().uppercase()}, ${now.dayOfMonth} ${now.monthName().uppercase()}",
                style = poppins.copy(fontSize = 9.sp, letterSpacing = 1.5.sp),
            )
        }
        EdgeBars(active = media.isPlaying && !reduceMotion, modifier = Modifier.align(Alignment.CenterStart))
        EdgeBars(active = media.isPlaying && !reduceMotion, modifier = Modifier.align(Alignment.CenterEnd), mirrored = true)
    }
}

/** Rotates content −90° and swaps its measured width/height so it lays out as a vertical strip. */
private fun Modifier.verticalUp() = this
    .layout { measurable, _ ->
        val p = measurable.measure(Constraints())
        layout(p.height, p.width) { p.place(-(p.width - p.height) / 2, (p.width - p.height) / 2) }
    }
    .rotate(-90f)

/** Spectrum-like strip of thin horizontal lines; smoothed noise while media plays (no RECORD_AUDIO). */
@Composable
private fun EdgeBars(active: Boolean, modifier: Modifier, mirrored: Boolean = false) {
    val count = 40
    val levels = remember { FloatArray(count) { 2f } }
    val targets = remember { FloatArray(count) { 2f } }
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        var tick = 0
        while (true) {
            withFrameNanos { t ->
                if (tick++ % 6 == 0) for (i in 0 until count) {
                    targets[i] = if (active) 2f + (kotlin.random.Random.nextFloat() * 16f) * (1f - kotlin.math.abs(i - count / 2f) / count) else 2f
                }
                for (i in 0 until count) levels[i] += (targets[i] - levels[i]) * 0.2f
                frame.longValue = t
            }
            if (!active && levels.all { it < 2.1f }) break
        }
    }
    Canvas(modifier.size(24.dp, 160.dp)) {
        frame.longValue
        val step = size.height / count
        for (i in 0 until count) {
            val len = levels[i].dp.toPx()
            val y = i * step
            val x0 = if (mirrored) size.width else 0f
            val x1 = if (mirrored) size.width - len else len
            drawLine(Color.White.copy(alpha = 0.7f), Offset(x0, y), Offset(x1, y), 1.dp.toPx())
        }
    }
}

@Composable
private fun DialAmbient(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val battery by vm.battery.collectAsState()
    val media by vm.media.collectAsState()
    val saira = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, color = DialTokens.peach)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.align(Alignment.Center).size(260.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension / 2f
                for (side in listOf(180f, 0f)) {
                    for (i in 0 until 18) {
                        val t = i / 17f
                        val ang = Math.toRadians((side - 45f + t * 90f).toDouble())
                        val alpha = 1f - kotlin.math.abs(t - 0.5f) * 1.6f
                        val dx = cos(ang).toFloat()
                        val dy = sin(ang).toFloat()
                        drawLine(
                            DialTokens.peach.copy(alpha = alpha.coerceIn(0.1f, 1f)),
                            Offset(c.x + dx * (r - 10.dp.toPx()), c.y + dy * (r - 10.dp.toPx())),
                            Offset(c.x + dx * r, c.y + dy * r),
                            1.5.dp.toPx(), StrokeCap.Round,
                        )
                    }
                }
            }
            Box(
                Modifier.align(Alignment.CenterEnd).offset(x = 15.dp).size(30.dp).border(1.dp, DialTokens.peach, CircleShape).background(Color.Black, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("${battery.level}", style = saira.copy(fontSize = 10.sp)) }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(now.clock(settings.uses24h(true)), style = saira.copy(fontSize = 40.sp))
                Text(
                    "${now.weekdayShort().uppercase()}, ${now.dayOfMonth} ${now.monthShort().uppercase()}",
                    style = saira.copy(fontSize = 10.sp, letterSpacing = 2.sp),
                )
            }
        }
        if (media.title.isNotEmpty()) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 32.dp, vertical = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous", tint = DialTokens.peach, modifier = Modifier.size(16.dp).clickable { vm.previousTrack() })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(media.title.uppercase(), style = saira.copy(fontSize = 8.sp, letterSpacing = 2.sp), maxLines = 1)
                    Text(media.artist.uppercase(), style = saira.copy(fontSize = 7.sp, color = DialTokens.peach.copy(alpha = 0.6f)), maxLines = 1)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next", tint = DialTokens.peach, modifier = Modifier.size(16.dp).clickable { vm.nextTrack() })
            }
        }
    }
}

@Composable
private fun MonolithAmbient(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val battery by vm.battery.collectAsState()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 32.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
            val big = TextStyle(fontFamily = Fonts.Montserrat, fontWeight = FontWeight.Black, fontSize = 30.sp, lineHeight = 32.sp, color = Color.White)
            Text(now.clock(settings.uses24h(false)), style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f)))
            Text("Good", style = big)
            Text(greetingFor(now.hour), style = big)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.size(16.dp, 3.dp).background(Color.White))
            Spacer(Modifier.height(10.dp))
            Text("${battery.level}%", style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f)))
        }
    }
}
