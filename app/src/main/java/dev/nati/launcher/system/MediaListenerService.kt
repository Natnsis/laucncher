package dev.nati.launcher.system

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.nati.launcher.container

/**
 * Notification access unlocks MediaSessionManager.getActiveSessions, and feeds the lock screen's
 * notification summary.
 */
class MediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        container.media.refresh()
        publish()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        container.media.refresh()
        container.notifications.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = publish()

    private fun publish() = container.notifications.update(runCatching { activeNotifications }.getOrNull())
}
