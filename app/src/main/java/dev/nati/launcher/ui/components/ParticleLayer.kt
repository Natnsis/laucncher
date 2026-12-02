package dev.nati.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import kotlin.random.Random

/**
 * Slow diagonal rain/dust specks (Mist). State lives in flat arrays and the draw lambda allocates
 * nothing; the frame loop only runs while [running].
 */
@Composable
fun ParticleLayer(running: Boolean, modifier: Modifier = Modifier, count: Int = 76, alpha: Float = 1f) {
    val density = LocalDensity.current.density
    val px = remember { FloatArray(count) }
    val py = remember { FloatArray(count) }
    val vx = remember { FloatArray(count) { (Random.nextFloat() * 8f - 4f) * density } }
    val vy = remember { FloatArray(count) { (Random.nextFloat() * 22f + 18f) * density } }
    val radius = remember { FloatArray(count) { (Random.nextFloat() + 0.8f) * density } }
    val colors = remember {
        Array(count) { i ->
            if (i % 9 == 0) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = Random.nextFloat() * 0.2f + 0.15f)
        }
    }
    val seeded = remember { booleanArrayOf(false) }
    val frame = remember { mutableLongStateOf(0L) }
    val bounds = remember { FloatArray(2) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { t ->
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.05f)
                last = t
                val w = bounds[0]
                val h = bounds[1]
                if (w > 0f) {
                    for (i in 0 until count) {
                        px[i] += vx[i] * dt
                        py[i] += vy[i] * dt
                        if (py[i] > h + 4f) { py[i] = -4f; px[i] = Random.nextFloat() * w }
                        if (px[i] < -4f) px[i] = w + 4f else if (px[i] > w + 4f) px[i] = -4f
                    }
                }
                frame.longValue = t
            }
        }
    }

    Canvas(modifier.fillMaxSize()) {
        frame.longValue // read to redraw each frame
        bounds[0] = size.width
        bounds[1] = size.height
        if (!seeded[0]) {
            for (i in 0 until count) { px[i] = Random.nextFloat() * size.width; py[i] = Random.nextFloat() * size.height }
            seeded[0] = true
        }
        for (i in 0 until count) {
            drawCircle(colors[i], radius[i], androidx.compose.ui.geometry.Offset(px[i], py[i]), alpha = alpha)
        }
    }
}
