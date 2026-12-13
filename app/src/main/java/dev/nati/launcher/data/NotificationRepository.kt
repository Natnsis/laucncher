package dev.nati.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.service.notification.StatusBarNotification
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One app with notifications waiting: its status-bar glyph (white silhouette) and how many. */
data class PendingNotice(val packageName: String, val glyph: Bitmap?, val count: Int)

/**
 * Notifications for the lock screen, fed by [dev.nati.launcher.system.MediaListenerService] once notification
 * access is granted. Holds at most [MAX_APPS] small glyphs, so it never grows with the shade.
 */
class NotificationRepository(private val context: Context) {
    private val _pending = MutableStateFlow<List<PendingNotice>>(emptyList())
    val pending: StateFlow<List<PendingNotice>> = _pending.asStateFlow()
    private val glyphs = HashMap<String, Bitmap?>()

    fun update(active: Array<StatusBarNotification>?) {
        val visible = active.orEmpty().filter { it.isClearable && !it.isOngoing && it.packageName != context.packageName }
        val byApp = visible.groupBy { it.packageName }
        val list = byApp.entries
            .sortedByDescending { (_, n) -> n.maxOf { it.postTime } }
            .take(MAX_APPS)
            .map { (pkg, n) -> PendingNotice(pkg, glyphs.getOrPut(pkg) { glyph(n.first()) }, n.size) }
        // Forget glyphs of apps that no longer notify.
        glyphs.keys.retainAll(list.map { it.packageName }.toSet())
        _pending.value = list
    }

    fun clear() {
        glyphs.clear()
        _pending.value = emptyList()
    }

    private fun glyph(sbn: StatusBarNotification): Bitmap? = runCatching {
        val d = sbn.notification.smallIcon?.loadDrawable(context) ?: return null
        val px = (24 * context.resources.displayMetrics.density).toInt()
        createBitmap(px, px).also { b ->
            d.setBounds(0, 0, px, px)
            d.setTint(android.graphics.Color.WHITE)
            d.draw(Canvas(b))
        }
    }.getOrNull()

    companion object {
        const val MAX_APPS = 8
    }
}
