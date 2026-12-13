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
import kotlin.random.Random

/** A user-picked image (toned), or [placeholder] while none is set / it is still decoding. */
@Composable
fun UserImageBackground(path: String, tone: ImageTone, maxSidePx: Int? = null, placeholder: @Composable () -> Unit) {
    val vm = LocalLauncher.current
    val config = LocalConfiguration.current
    // Full-screen by default; thumbnails pass a small size so they don't hold screen-sized bitmaps.
    val maxSide = maxSidePx ?: with(LocalDensity.current) { maxOf(config.screenHeightDp, config.screenWidthDp) * density }.toInt()
    val image by produceState(vm.images.cached(path, maxSide, tone), path) {
        value = if (path.isBlank()) null else vm.images.load(path, maxSide, tone)
    }
    val img = image
    if (img == null) placeholder()
    else Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
