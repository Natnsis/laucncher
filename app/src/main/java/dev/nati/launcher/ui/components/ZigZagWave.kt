package dev.nati.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Hand-drawn EKG-like polyline: ~5 sharp irregular peaks over 90dp, then a 70dp tail ending a little
 * lower. While [playing], each vertex springs toward a new random height every 180 ms.
 */
@Composable
fun ZigZagWave(color: Color, playing: Boolean, modifier: Modifier = Modifier, strokeWidth: Dp = 2.dp) {
    // Base shape in dp: x positions and y offsets from the midline (negative = up).
    val xs = remember { floatArrayOf(0f, 9f, 18f, 28f, 37f, 48f, 57f, 68f, 78f, 90f, 160f) }
    val base = remember { floatArrayOf(0f, -18f, 10f, -26f, 6f, -14f, 12f, -22f, 4f, -6f, 5f) }
    val ys = remember { Array(base.size) { Animatable(base[it]) } }
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(playing, reduceMotion) {
        if (!playing || reduceMotion) return@LaunchedEffect
        while (true) {
            ys.forEachIndexed { i, a ->
                // First and tail vertices stay anchored so the line keeps its silhouette.
                if (i == 0 || i >= ys.size - 2) return@forEachIndexed
                val sign = if (base[i] < 0) -1f else 1f
                val amp = if (sign < 0) Random.nextFloat() * 16f + 10f else Random.nextFloat() * 10f + 2f
                launch { a.animateTo(sign * amp, spring(dampingRatio = 0.6f, stiffness = 300f)) }
            }
            delay(180)
        }
    }

    val path = remember { Path() }
    Canvas(modifier.size(160.dp, 56.dp)) {
        val mid = size.height / 2f
        path.reset()
        for (i in xs.indices) {
            val x = xs[i].dp.toPx()
            val y = mid + ys[i].value.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter))
    }
}
