package dev.nati.launcher.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast

object SystemActions {
    /** StatusBarManager.expandNotificationsPanel is hidden API; reflection with a graceful no-op fallback. */
    @SuppressLint("WrongConstant")
    fun expandNotifications(context: Context) {
        runCatching {
            val sbm = context.getSystemService("statusbar")
            sbm.javaClass.getMethod("expandNotificationsPanel").invoke(sbm)
        }
    }

    fun lockScreen(context: Context): Boolean {
        val service = LockAccessibilityService.instance
        if (service != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        }
        Toast.makeText(context, "Enable the launcher's accessibility service to lock with a double-tap", Toast.LENGTH_LONG).show()
        open(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        return false
    }

    fun isLockServiceEnabled() = LockAccessibilityService.instance != null

    fun webSearch(context: Context, query: String) {
        val search = Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, query)
        if (!open(context, search)) {
            open(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))))
        }
    }

    fun openAssistant(context: Context) {
        if (!open(context, Intent(Intent.ACTION_VOICE_COMMAND))) open(context, Intent(Intent.ACTION_ASSIST))
    }

    fun openClock(context: Context) {
        open(context, Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))
    }

    fun openCalendar(context: Context) {
        open(context, Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time")))
    }

    fun openNotificationAccess(context: Context) =
        open(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openOverlayPermission(context: Context) = open(
        context,
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}")),
    )
    fun openAccessibility(context: Context) = open(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    fun openDreamSettings(context: Context) = open(context, Intent(Settings.ACTION_DREAM_SETTINGS))

    fun openAppSettings(context: Context) = open(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )

    fun isDefaultHome(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
        }
        val resolve = context.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        return resolve?.activityInfo?.packageName == context.packageName
    }

    fun homeRoleIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }

    fun open(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
