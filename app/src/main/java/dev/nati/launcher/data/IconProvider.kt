package dev.nati.launcher.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import kotlin.math.abs

data class IconPackInfo(val packageName: String, val label: String)

/**
 * Produces white glyph masks for apps (tinted at draw time with ColorFilter), in this order:
 * icon pack drawable → Android 13 themed monochrome layer → luminance-threshold of the regular icon.
 */
class IconProvider(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    // Bounded by bytes, not entries: each app is cached at a few sizes and native icons can be ~300 KB.
    private val cache = object : LruCache<String, ImageBitmap>(cacheBytes()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    @Volatile private var packPackage: String = ""
    @Volatile private var packMap: Map<String, String> = emptyMap()
    @Volatile private var packRes: Resources? = null

    fun cached(app: AppEntry, sizePx: Int): ImageBitmap? = cache.get(cacheKey(app, sizePx))

    fun cachedNative(app: AppEntry, sizePx: Int): ImageBitmap? = cache.get(nativeKey(app, sizePx))

    suspend fun icon(app: AppEntry, sizePx: Int): ImageBitmap = withContext(Dispatchers.Default) {
        val key = cacheKey(app, sizePx)
        cache.get(key) ?: render(app, sizePx).also { cache.put(key, it) }
    }

    /** The app's own full-colour icon (or the icon pack's), shaped the way the system launcher shows it. */
    suspend fun nativeIcon(app: AppEntry, sizePx: Int): ImageBitmap = withContext(Dispatchers.Default) {
        val key = nativeKey(app, sizePx)
        cache.get(key) ?: run {
            val drawable = packDrawable(app) ?: runCatching {
                launcherApps.resolveActivity(Intent(Intent.ACTION_MAIN).setComponent(app.component), app.user)?.getIcon(0)
            }.getOrNull() ?: runCatching { context.packageManager.getApplicationIcon(app.packageName) }.getOrNull()
            val bmp = drawable?.let { drawToBitmap(it, sizePx, cropAdaptive = false).asImageBitmap() } ?: placeholderGlyph(sizePx)
            bmp.also { cache.put(key, it) }
        }
    }

    private fun cacheKey(app: AppEntry, sizePx: Int) = "${app.key}@$sizePx@$packPackage"
    private fun nativeKey(app: AppEntry, sizePx: Int) = "native:${cacheKey(app, sizePx)}"

    private fun render(app: AppEntry, size: Int): ImageBitmap {
        packDrawable(app)?.let { return maskFromDrawable(it, size, cropAdaptive = false) }

        val info = runCatching {
            launcherApps.resolveActivity(Intent(Intent.ACTION_MAIN).setComponent(app.component), app.user)
        }.getOrNull()
        val drawable = info?.getIcon(0) ?: runCatching { context.packageManager.getApplicationIcon(app.packageName) }.getOrNull()
            ?: return placeholderGlyph(size)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            drawable.monochrome?.let { mono ->
                return alphaToWhite(drawToBitmap(mono, size, cropAdaptive = true))
            }
        }
        return maskFromDrawable(drawable, size, cropAdaptive = drawable is AdaptiveIconDrawable)
    }

    /**
     * Luminance-threshold fallback: keep the pixels whose luminance differs clearly from the icon's
     * background tone, so a white "play" triangle on a red tile becomes the glyph. Falls back to the
     * plain silhouette when that leaves almost nothing.
     */
    private fun maskFromDrawable(drawable: Drawable, size: Int, cropAdaptive: Boolean): ImageBitmap {
        val adaptive = drawable as? AdaptiveIconDrawable
        val fg = adaptive?.foreground
        val bgLum: Float
        val bitmap: Bitmap
        if (adaptive != null && fg != null) {
            bitmap = drawToBitmap(fg, size, cropAdaptive)
            bgLum = adaptive.background?.let { averageLuminance(drawToBitmap(it, 16, false)) } ?: 0f
        } else {
            bitmap = drawToBitmap(drawable, size, cropAdaptive)
            bgLum = borderLuminance(bitmap)
        }
        val px = IntArray(size * size)
        bitmap.getPixels(px, 0, size, 0, 0, size, size)
        val out = IntArray(px.size)
        var kept = 0
        var opaque = 0
        for (i in px.indices) {
            val c = px[i]
            val a = Color.alpha(c)
            if (a < 40) continue
            opaque++
            val lum = luminance(c)
            if (abs(lum - bgLum) > 0.22f) {
                out[i] = Color.argb(a, 255, 255, 255)
                kept++
            }
        }
        val useSilhouette = kept < opaque * 0.04f || (adaptive == null && kept > opaque * 0.92f && opaque > size * size * 0.8f)
        if (useSilhouette) {
            for (i in px.indices) out[i] = Color.argb(Color.alpha(px[i]), 255, 255, 255)
        }
        val result = createBitmap(size, size)
        result.setPixels(out, 0, size, 0, 0, size, size)
        return result.asImageBitmap()
    }

    private fun alphaToWhite(bitmap: Bitmap): ImageBitmap {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) px[i] = Color.argb(Color.alpha(px[i]), 255, 255, 255)
        bitmap.setPixels(px, 0, w, 0, 0, w, h)
        return bitmap.asImageBitmap()
    }

    /** Adaptive layers are 108dp with a 72dp visible area; crop to the middle so glyphs fill the slot. */
    private fun drawToBitmap(d: Drawable, size: Int, cropAdaptive: Boolean): Bitmap {
        val bmp = createBitmap(size, size)
        val canvas = Canvas(bmp)
        if (cropAdaptive) {
            val pad = (size * 0.25f).toInt()
            d.setBounds(-pad, -pad, size + pad, size + pad)
        } else {
            d.setBounds(0, 0, size, size)
        }
        d.draw(canvas)
        return bmp
    }

    private fun luminance(c: Int): Float =
        (0.2126f * Color.red(c) + 0.7152f * Color.green(c) + 0.0722f * Color.blue(c)) / 255f

    private fun averageLuminance(b: Bitmap): Float {
        var sum = 0f
        var n = 0
        for (y in 0 until b.height) for (x in 0 until b.width) {
            val c = b.getPixel(x, y)
            if (Color.alpha(c) > 40) { sum += luminance(c); n++ }
        }
        return if (n == 0) 0f else sum / n
    }

    /** Samples a ring just inside the edge, which for legacy square/round icons is the tile colour. */
    private fun borderLuminance(b: Bitmap): Float {
        val s = b.width
        val inset = s / 6
        var sum = 0f
        var n = 0
        for (i in inset until s - inset step 2) {
            for (c in intArrayOf(b.getPixel(i, inset), b.getPixel(i, s - inset - 1), b.getPixel(inset, i), b.getPixel(s - inset - 1, i))) {
                if (Color.alpha(c) > 200) { sum += luminance(c); n++ }
            }
        }
        return if (n == 0) -1f else sum / n
    }

    private fun placeholderGlyph(size: Int): ImageBitmap {
        val bmp = createBitmap(size, size)
        val canvas = Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.3f, paint)
        return bmp.asImageBitmap()
    }

    // ---- icon packs (ADW / Nova appfilter.xml standard) ----

    fun installedIconPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val intents = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme")
        return intents.flatMap { action ->
            pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA).map { it.activityInfo.packageName }
        }.distinct().map { pkg ->
            IconPackInfo(pkg, runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg))
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun setIconPack(pkg: String) = withContext(Dispatchers.IO) {
        if (pkg == packPackage) return@withContext
        packPackage = pkg
        cache.evictAll()
        if (pkg.isBlank()) {
            packMap = emptyMap(); packRes = null; return@withContext
        }
        val res = runCatching { context.packageManager.getResourcesForApplication(pkg) }.getOrNull()
        packRes = res
        packMap = res?.let { parseAppFilter(it, pkg) }.orEmpty()
    }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(res: Resources, pkg: String): Map<String, String> {
        val map = HashMap<String, String>()
        val parser: XmlPullParser = run {
            val id = res.getIdentifier("appfilter", "xml", pkg)
            if (id != 0) res.getXml(id) else {
                val stream = runCatching { res.assets.open("appfilter.xml") }.getOrNull() ?: return map
                android.util.Xml.newPullParser().apply { setInput(stream, null) }
            }
        }
        runCatching {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (comp != null && drawable != null) {
                        // ComponentInfo{pkg/cls}
                        val inner = comp.substringAfter('{', "").substringBefore('}', "")
                        if (inner.isNotEmpty()) map[inner] = drawable
                    }
                }
                event = parser.next()
            }
        }
        return map
    }

    @SuppressLint("DiscouragedApi", "UseCompatLoadingForDrawables")
    private fun packDrawable(app: AppEntry): Drawable? {
        val res = packRes ?: return null
        val name = packMap[app.component.flattenToString()]
            ?: packMap["${app.packageName}/${app.component.className.removePrefix(app.packageName)}"]
            ?: return null
        val id = res.getIdentifier(name, "drawable", packPackage)
        if (id == 0) return null
        return runCatching { res.getDrawable(id, null) }.getOrNull()
    }
}

/** 1/16 of the heap, at most 24 MB: enough for every visible icon at each size in use. */
private fun cacheBytes(): Int = (Runtime.getRuntime().maxMemory() / 16).coerceAtMost(24L * 1024 * 1024).toInt()
