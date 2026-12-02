package dev.nati.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.core.graphics.createBitmap
import dev.nati.launcher.data.ImageTone
import dev.nati.launcher.ui.theme.MistTokens
import dev.nati.launcher.ui.theme.MonolithTokens
import kotlin.random.Random

/** A user-picked image (toned), or [placeholder] while none is set / it is still decoding. */
@Composable
fun UserImageBackground(path: String, tone: ImageTone, placeholder: @Composable () -> Unit) {
    val vm = LocalLauncher.current
    val config = LocalConfiguration.current
    val maxSide = with(LocalDensity.current) { maxOf(config.screenHeightDp, config.screenWidthDp) * density }.toInt()
    val image by produceState(vm.images.cached(path, maxSide, tone), path) {
        value = if (path.isBlank()) null else vm.images.load(path, maxSide, tone)
    }
    val img = image
    if (img == null) placeholder()
    else Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
}

/** Generated stand-in for the Monolith photo: pale sky → mountain peak in a cloud band → near-black ground. */
@Composable
fun MonolithPlaceholder() {
    val noise = rememberNoise()
    val puffs = remember {
        val rnd = Random(3)
        List(26) { Triple(rnd.nextFloat() * 1.2f - 0.1f, 0.45f + rnd.nextFloat() * 0.05f, 0.07f + rnd.nextFloat() * 0.1f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.verticalGradient(
                0f to MonolithTokens.bgTop, 0.3f to MonolithTokens.bgTop, 0.44f to Color(0xFFCFCBCA),
                0.5f to Color(0xFF3A393B), 0.56f to MonolithTokens.bgBottom, 1f to MonolithTokens.bgBottom,
            ),
        )
        // Peak: dark rock with a faint warm sunlit edge on the left face.
        val peak = Path().apply {
            moveTo(w * 0.18f, h * 0.47f)
            lineTo(w * 0.40f, h * 0.395f)
            lineTo(w * 0.50f, h * 0.36f)
            lineTo(w * 0.555f, h * 0.335f)
            lineTo(w * 0.585f, h * 0.345f)
            lineTo(w * 0.63f, h * 0.37f)
            lineTo(w * 0.76f, h * 0.41f)
            lineTo(w * 0.92f, h * 0.47f)
            close()
        }
        drawPath(peak, Brush.horizontalGradient(0f to Color(0xFF7A5C50), 0.42f to Color(0xFF3A3230), 0.6f to Color(0xFF242223), 1f to Color(0xFF1C1B1C)))
        // Cloud band: overlapping soft puffs so no hard edges.
        puffs.forEach { (x, y, r) -> softPuff(Offset(x * w, y * h), r * w, 0.55f) }
        softPuff(Offset(w * 0.5f, h * 0.475f), w * 0.5f, 0.3f)
        drawRect(ShaderBrush(ImageShader(noise, TileMode.Repeated, TileMode.Repeated)), alpha = 0.06f)
    }
}

private fun DrawScope.softPuff(c: Offset, r: Float, alpha: Float) {
    drawCircle(
        Brush.radialGradient(0f to Color.White.copy(alpha = alpha), 0.55f to Color.White.copy(alpha = alpha * 0.6f), 1f to Color.White.copy(alpha = 0f), center = c, radius = r),
        radius = r, center = c,
    )
}

/** Generated stand-in for the Mist forest photo: foggy glow upper-middle, layered pine silhouettes. */
@Composable
fun MistPlaceholder() {
    val noise = rememberNoise()
    val trees = remember {
        val rnd = Random(7)
        List(3) { layer -> List(14) { Triple(rnd.nextFloat(), rnd.nextFloat() * 0.08f + 0.1f + layer * 0.05f, layer) } }
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(0f to Color(0xFF4A474C), 0.35f to Color(0xFF5E5A60), 1f to MistTokens.bg))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFB3AFB5).copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.5f, h * 0.3f), w * 0.7f),
            radius = w * 0.7f, center = Offset(w * 0.5f, h * 0.3f),
        )
        trees.forEach { layer ->
            layer.forEach { (x, treeH, depth) ->
                val base = h * (0.55f + depth * 0.08f)
                val th = h * treeH
                val tw = th * 0.32f
                val cx = x * w
                val shade = when (depth) { 0 -> Color(0xFF6A666C); 1 -> Color(0xFF4A474C); else -> Color(0xFF333236) }
                val p = Path().apply {
                    moveTo(cx, base - th)
                    lineTo(cx + tw / 2, base)
                    lineTo(cx + tw / 2, h)
                    lineTo(cx - tw / 2, h)
                    lineTo(cx - tw / 2, base)
                    close()
                }
                drawPath(p, shade, alpha = 0.35f + depth * 0.15f)
            }
            // Fog between depth layers so far trees dissolve.
            drawRect(Brush.verticalGradient(0.35f to Color.Transparent, 0.62f to Color(0xFF8E8A90).copy(alpha = 0.22f), 0.85f to Color.Transparent))
        }
        drawRect(Brush.verticalGradient(0.5f to Color.Transparent, 0.82f to MistTokens.bg))
        drawRect(ShaderBrush(ImageShader(noise, TileMode.Repeated, TileMode.Repeated)), alpha = 0.08f)
    }
}

/** 128×128 grey noise tile, generated once. */
@Composable
fun rememberNoise(): ImageBitmap = remember { noiseTile }

private val noiseTile: ImageBitmap by lazy {
    val size = 128
    val rnd = Random(42)
    val px = IntArray(size * size) {
        val v = rnd.nextInt(256)
        (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    createBitmap(size, size).apply { setPixels(px, 0, size, 0, 0, size, size) }.asImageBitmap()
}

@Composable
fun FullBleed(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) { content() }
