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
import kotlin.math.cos
import kotlin.math.sin

/** In-launcher stand-in for the AOD frames [B1] / [C4]; also hosted by the screensaver. Tap to dismiss. */
@Composable
fun AmbientScreen(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val vm = LocalLauncher.current
    Box(modifier.clickable(indication = null, interactionSource = null) { vm.ambientVisible = false }) {
        DialAmbient(settings)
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

