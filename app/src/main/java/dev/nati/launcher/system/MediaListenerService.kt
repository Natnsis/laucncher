package dev.nati.launcher.system

import android.service.notification.NotificationListenerService
import dev.nati.launcher.container

/** Exists only so the user can grant notification access, which unlocks MediaSessionManager.getActiveSessions. */
class MediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        container.media.refresh()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        container.media.refresh()
    }
}
