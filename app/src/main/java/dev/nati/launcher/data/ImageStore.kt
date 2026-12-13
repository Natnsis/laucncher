package dev.nati.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import dev.nati.launcher.R
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ImageTone {
    /** Near-monochrome with a little contrast (saturation 0.15). */
    MUTED,
    /** Dial: duotone #1A1412 → #F3D3C3. */
    DUOTONE,
    /** The image as it is. */
    ORIGINAL,
}

/** User-picked images, copied into app-private storage, then decoded downsampled and toned once. */
@android.annotation.SuppressLint("DiscouragedApi")
class ImageStore(private val context: Context) {
    private val dir = File(context.filesDir, "images").apply { mkdirs() }
    // A wallpaper at screen size is ~10 MB; keep at most 1/8 of the heap (≤ 40 MB) of decoded images.
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).coerceAtMost(40L * 1024 * 1024).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    /** Copies [uri] into private storage (max 1600 px side) and returns the stored path. */
    suspend fun import(uri: Uri, name: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val sample = sampleSize(max(bounds.outWidth, bounds.outHeight), 1600)
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null
            dir.listFiles { f -> f.name.startsWith("$name-") }?.forEach { it.delete() }
            val file = File(dir, "$name-${System.currentTimeMillis()}.jpg")
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            file.absolutePath
        }.getOrNull()
    }

    fun cached(path: String, maxSide: Int, tone: ImageTone): ImageBitmap? = cache.get("$path|$maxSide|$tone")

    suspend fun load(path: String, maxSide: Int, tone: ImageTone): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        val key = "$path|$maxSide|$tone"
        cache.get(key)?.let { return@withContext it }
        runCatching {
            // "res:<drawable name>" loads a bundled default image.
            val resId = if (path.startsWith(RES)) {
                BUNDLED[path.removePrefix(RES)] ?: 0
            } else 0
            fun decode(opts: BitmapFactory.Options) =
                if (resId != 0) BitmapFactory.decodeResource(context.resources, resId, opts) else BitmapFactory.decodeFile(path, opts)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            decode(bounds)
            val sample = sampleSize(max(bounds.outWidth, bounds.outHeight), maxSide)
            var bmp = decode(BitmapFactory.Options().apply { inSampleSize = sample; inScaled = false })
                ?: return@runCatching null
            val longest = max(bmp.width, bmp.height)
            if (longest > maxSide) {
                val f = maxSide.toFloat() / longest
                bmp = bmp.scale((bmp.width * f).toInt().coerceAtLeast(1), (bmp.height * f).toInt().coerceAtLeast(1))
            }
            applyTone(bmp, tone).asImageBitmap().also { cache.put(key, it) }
        }.getOrNull()
    }

    private fun applyTone(src: Bitmap, tone: ImageTone): Bitmap {
        if (tone == ImageTone.ORIGINAL) return src
        val matrix = when (tone) {
            ImageTone.MUTED -> ColorMatrix().apply {
                setSaturation(0.15f)
                postConcat(contrast(1.12f))
            }
            ImageTone.DUOTONE -> duotone(0x1A1412, 0xF3D3C3)
            ImageTone.ORIGINAL -> ColorMatrix()
        }
        val out = createBitmap(src.width, src.height)
        Canvas(out).drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) })
        return out
    }

    private fun contrast(c: Float): ColorMatrix {
        val t = (1f - c) * 128f
        return ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f))
    }

    /** Maps luminance linearly between two colours. */
    private fun duotone(dark: Int, light: Int): ColorMatrix {
        val lr = 0.2126f; val lg = 0.7152f; val lb = 0.0722f
        fun row(d: Int, l: Int): FloatArray {
            val delta = (l - d) / 255f
            return floatArrayOf(lr * delta, lg * delta, lb * delta, 0f, d.toFloat())
        }
        val r = row(dark shr 16 and 0xFF, light shr 16 and 0xFF)
        val g = row(dark shr 8 and 0xFF, light shr 8 and 0xFF)
        val b = row(dark and 0xFF, light and 0xFF)
        return ColorMatrix(r + g + b + floatArrayOf(0f, 0f, 0f, 1f, 0f))
    }

    companion object {
        const val RES = "res:"
        /** Bundled defaults: user image 1 (mountains) and 2 (forest). */
        const val MOUNTAINS = "res:wall_mountains"
        const val FOREST = "res:wall_forest"

        // Direct R references (not getIdentifier) so release resource shrinking keeps the wallpapers.
        private val BUNDLED = mapOf(
            "wall_mountains" to R.drawable.wall_mountains,
            "wall_forest" to R.drawable.wall_forest,
            "wall_flight" to R.drawable.wall_flight,
            "wall_clover" to R.drawable.wall_clover,
            "wall_fuji" to R.drawable.wall_fuji,
            "wall_paris" to R.drawable.wall_paris,
            "wall_signal" to R.drawable.wall_signal,
            "wall_indigo" to R.drawable.wall_indigo,
            "wall_lily" to R.drawable.wall_lily,
            "wall_lotus" to R.drawable.wall_lotus,
            "wall_blossom" to R.drawable.wall_blossom,
        )
    }

    private fun sampleSize(longest: Int, target: Int): Int {
        var s = 1
        while (longest / (s * 2) >= target) s *= 2
        return s
    }
}
