package dev.nati.launcher

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import dev.nati.launcher.ui.LauncherViewModel
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.ReferenceScale
import dev.nati.launcher.ui.lock.LockScreen

/**
 * The themed lock screen. It sits on top of the system keyguard (showWhenLocked) and, on unlock, asks the
 * system to dismiss the keyguard, so PIN / fingerprint security stays the system's own.
 */
class LockActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()

    // Unlocked some other way (fingerprint on the bouncer, smart lock): get out of the way.
    private val unlocked = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        onBackPressedDispatcher.addCallback(this) { }
        ContextCompat.registerReceiver(this, unlocked, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED)
        setContent {
            val settings by vm.settings.collectAsState()
            CompositionLocalProvider(LocalLauncher provides vm) {
                ReferenceScale { LockScreen(settings, onUnlock = ::unlock, onFingerprint = ::fingerprintTouched, onCamera = ::openCamera) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onStop() {
        super.onStop()
        vm.onStop()
    }

    override fun onDestroy() {
        unregisterReceiver(unlocked)
        super.onDestroy()
    }

    private fun unlock() {
        val km = getSystemService(KeyguardManager::class.java)
        if (km == null || !km.isKeyguardLocked) {
            finish()
            return
        }
        km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = finish()
        })
    }

    /**
     * Under-display sensors keep listening while this screen covers the keyguard (Android 12+), so a finger here
     * usually unlocks directly and USER_PRESENT closes us. Only if nothing happened ask for the system check.
     */
    private fun fingerprintTouched() {
        window.decorView.postDelayed({
            if (!isFinishing && getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) unlock()
        }, 900)
    }

    /** The secure camera runs over the keyguard without unlocking. */
    private fun openCamera() {
        runCatching { startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE)) }
            .onFailure { unlock() }
    }

    companion object {
        fun show(context: Context) = runCatching {
            context.startActivity(
                Intent(context, LockActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                ),
            )
        }
    }
}
