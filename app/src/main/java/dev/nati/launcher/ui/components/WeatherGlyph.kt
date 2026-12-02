package dev.nati.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.nati.launcher.data.WeatherCodes

/** The one coloured element in Mist: sun / cloud / rain glyph drawn from the WMO code. */
@Composable
fun WeatherGlyph(code: Int, isDay: Boolean, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val kind = WeatherCodes.kind(code)
    Canvas(modifier.size(size)) {
        val s = this.size.width
        val sunColor = if (isDay) Color(0xFFFFC53D) else Color(0xFFE8E4D8)
        when (kind) {
            WeatherCodes.Kind.CLEAR -> sun(Offset(s * 0.5f, s * 0.5f), s * 0.22f, sunColor, rays = isDay)
            WeatherCodes.Kind.PARTLY -> {
                sun(Offset(s * 0.62f, s * 0.36f), s * 0.18f, sunColor, rays = isDay)
                cloud(Offset(s * 0.42f, s * 0.62f), s, Color(0xFFF2F2F4))
            }
            WeatherCodes.Kind.CLOUD, WeatherCodes.Kind.FOG -> {
                cloud(Offset(s * 0.6f, s * 0.42f), s * 0.8f, Color(0xFFB9BCC4))
                cloud(Offset(s * 0.45f, s * 0.6f), s, Color(0xFFF2F2F4))
            }
            WeatherCodes.Kind.RAIN, WeatherCodes.Kind.STORM, WeatherCodes.Kind.SNOW -> {
                sun(Offset(s * 0.66f, s * 0.3f), s * 0.15f, sunColor, rays = false)
                cloud(Offset(s * 0.45f, s * 0.48f), s, Color(0xFFF2F2F4))
                val drop = if (kind == WeatherCodes.Kind.SNOW) Color.White else Color(0xFF5AB2FF)
                for (i in 0..2) {
                    val x = s * (0.3f + i * 0.17f)
                    drawLine(drop, Offset(x, s * 0.72f), Offset(x - s * 0.05f, s * 0.9f), s * 0.06f, StrokeCap.Round)
                }
            }
        }
    }
}

private fun DrawScope.sun(c: Offset, r: Float, color: Color, rays: Boolean) {
    drawCircle(color, r, c)
    if (!rays) return
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val dx = kotlin.math.cos(a).toFloat()
        val dy = kotlin.math.sin(a).toFloat()
        drawLine(color, Offset(c.x + dx * r * 1.35f, c.y + dy * r * 1.35f), Offset(c.x + dx * r * 1.75f, c.y + dy * r * 1.75f), r * 0.22f, StrokeCap.Round)
    }
}

private fun DrawScope.cloud(c: Offset, s: Float, color: Color) {
    drawCircle(color, s * 0.16f, Offset(c.x - s * 0.14f, c.y + s * 0.02f))
    drawCircle(color, s * 0.21f, Offset(c.x + s * 0.02f, c.y - s * 0.05f))
    drawCircle(color, s * 0.15f, Offset(c.x + s * 0.18f, c.y + s * 0.03f))
    drawRect(color, Offset(c.x - s * 0.14f, c.y), androidx.compose.ui.geometry.Size(s * 0.32f, s * 0.18f))
}
