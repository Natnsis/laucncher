package dev.nati.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import dev.nati.launcher.LockActivity

/**
 * Restyles the phone's lock screen: as the screen goes off, [LockActivity] is raised over the keyguard in the
 * launcher's theme and clock. It has no settings of its own; it is on while the app may draw over other apps,
 * which is also what Android requires to start it from the background.
 */
class LockScreenController(private val context: Context) {
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (!Settings.canDrawOverlays(context)) return
            // Proximity sensor during a call also turns the screen off; don't cover the call.
            val mode = context.getSystemService(AudioManager::class.java)?.mode
            if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION) return
            LockActivity.show(context)
        }
    }

    init {
        ContextCompat.registerReceiver(context, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}
