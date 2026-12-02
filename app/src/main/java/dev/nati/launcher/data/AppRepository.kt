package dev.nati.launcher.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import android.view.View
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Apps for every profile from [LauncherApps], kept fresh via [LauncherApps.Callback].
 * The list is cached to disk so the next cold start paints home before the PackageManager query returns.
 */
class AppRepository(private val context: Context, private val scope: CoroutineScope) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val cacheFile = File(context.filesDir, "apps.cache")

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    /** All launchable activities except this launcher, sorted by label. Hidden apps are NOT filtered here. */
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) = reload()
        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) = reload()
    }

    init {
        scope.launch(Dispatchers.IO) {
            readCache()?.let { if (_apps.value.isEmpty()) _apps.value = it }
            reload()
        }
        launcherApps.registerCallback(callback, android.os.Handler(android.os.Looper.getMainLooper()))
    }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            val fresh = runCatching { query() }.onFailure { Log.w(TAG, "app query failed", it) }.getOrNull()
                ?: return@launch
            _apps.value = fresh
            writeCache(fresh)
        }
    }

    private fun query(): List<AppEntry> {
        val me = Process.myUserHandle()
        return userManager.userProfiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            launcherApps.getActivityList(null, user)
                .filter { it.componentName.packageName != context.packageName }
                .map { it.toEntry(user, serial, user != me) }
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    private fun LauncherActivityInfo.toEntry(user: UserHandle, serial: Long, work: Boolean) = AppEntry(
        key = keyOf(componentName, serial),
        label = label?.toString()?.trim().orEmpty().ifEmpty { componentName.packageName },
        component = componentName,
        user = user,
        userSerial = serial,
        category = Categoriser.categorise(componentName.packageName, applicationInfo),
        isWorkProfile = work,
    )

    fun activityInfo(app: AppEntry): LauncherActivityInfo? = runCatching {
        launcherApps.resolveActivity(Intent(Intent.ACTION_MAIN).setComponent(app.component), app.user)
    }.getOrNull()

    fun launch(app: AppEntry, bounds: Rect?, sourceView: View?) {
        val opts: Bundle? = if (bounds != null && sourceView != null) {
            ActivityOptions.makeScaleUpAnimation(
                sourceView, bounds.left, bounds.top, bounds.width(), bounds.height(),
            ).toBundle()
        } else null
        runCatching { launcherApps.startMainActivity(app.component, app.user, bounds, opts) }
            .onFailure { Log.w(TAG, "launch failed for ${app.key}", it) }
    }

    fun openAppInfo(app: AppEntry) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
    }

    fun uninstall(app: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .putExtra(Intent.EXTRA_USER, app.user)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Finds an app for a slot value: an exact key, or (for defaults) the first activity of a package. */
    fun resolveSlot(value: String, apps: List<AppEntry>): AppEntry? {
        if (value.isBlank()) return null
        return apps.firstOrNull { it.key == value }
            ?: apps.firstOrNull { it.packageName == value && !it.isWorkProfile }
    }

    private fun writeCache(list: List<AppEntry>) = runCatching {
        cacheFile.writeText(
            list.joinToString("\n") { "${it.component.flattenToString()}\t${it.userSerial}\t${it.label}\t${it.category.name}" },
        )
    }

    private suspend fun readCache(): List<AppEntry>? = withContext(Dispatchers.IO) {
        runCatching {
            if (!cacheFile.exists()) return@runCatching null
            val me = Process.myUserHandle()
            cacheFile.readLines().mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < 4) return@mapNotNull null
                val component = ComponentName.unflattenFromString(parts[0]) ?: return@mapNotNull null
                val serial = parts[1].toLongOrNull() ?: return@mapNotNull null
                val user = userManager.getUserForSerialNumber(serial) ?: return@mapNotNull null
                AppEntry(
                    key = keyOf(component, serial),
                    label = parts[2],
                    component = component,
                    user = user,
                    userSerial = serial,
                    category = runCatching { AppCategory.valueOf(parts[3]) }.getOrDefault(AppCategory.UTILITIES),
                    isWorkProfile = user != me,
                )
            }
        }.getOrNull()
    }

    companion object {
        private const val TAG = "AppRepository"
        fun keyOf(component: ComponentName, serial: Long) = "${component.flattenToString()}#$serial"
    }
}

/** Auto-assigns a drawer category from [ApplicationInfo.category] plus a package-name map. */
object Categoriser {
    private val byPackage: List<Pair<String, AppCategory>> = listOf(
        "com.android.settings" to AppCategory.SETTINGS,
        "com.google.android.apps.wellbeing" to AppCategory.SETTINGS,
        "com.android.vending" to AppCategory.SETTINGS,
        "com.google.android.gms" to AppCategory.SETTINGS,
        "launcher" to AppCategory.SETTINGS,
        "kustom" to AppCategory.SETTINGS,
        "dialer" to AppCategory.CONTACTS,
        "contacts" to AppCategory.CONTACTS,
        "messaging" to AppCategory.CONTACTS,
        "mms" to AppCategory.CONTACTS,
        "com.google.android.gm" to AppCategory.CONTACTS,
        "outlook" to AppCategory.CONTACTS,
        "whatsapp" to AppCategory.CONTACTS,
        "telegram" to AppCategory.CONTACTS,
        "org.thoughtcrime.securesms" to AppCategory.CONTACTS,
        "skype" to AppCategory.CONTACTS,
        "com.facebook" to AppCategory.SOCIAL,
        "instagram" to AppCategory.SOCIAL,
        "twitter" to AppCategory.SOCIAL,
        "musically" to AppCategory.SOCIAL,
        "tiktok" to AppCategory.SOCIAL,
        "reddit" to AppCategory.SOCIAL,
        "snapchat" to AppCategory.SOCIAL,
        "discord" to AppCategory.SOCIAL,
        "linkedin" to AppCategory.SOCIAL,
        "pinterest" to AppCategory.SOCIAL,
        "threads" to AppCategory.SOCIAL,
        "youtube" to AppCategory.MEDIA,
        "netflix" to AppCategory.MEDIA,
        "spotify" to AppCategory.MEDIA,
        "music" to AppCategory.MEDIA,
        "photos" to AppCategory.MEDIA,
        "gallery" to AppCategory.MEDIA,
        "camera" to AppCategory.MEDIA,
        "video" to AppCategory.MEDIA,
        "podcast" to AppCategory.MEDIA,
        "calculator" to AppCategory.TOOLS,
        "calendar" to AppCategory.TOOLS,
        "deskclock" to AppCategory.TOOLS,
        "clock" to AppCategory.TOOLS,
        "docs" to AppCategory.TOOLS,
        "drive" to AppCategory.TOOLS,
        "keep" to AppCategory.TOOLS,
        "notes" to AppCategory.TOOLS,
        "files" to AppCategory.TOOLS,
        "documentsui" to AppCategory.TOOLS,
        "onedrive" to AppCategory.TOOLS,
        "office" to AppCategory.TOOLS,
        "termux" to AppCategory.TOOLS,
    )

    fun categorise(pkg: String, info: ApplicationInfo?): AppCategory {
        val lower = pkg.lowercase()
        byPackage.firstOrNull { (needle, _) -> lower == needle || lower.contains(needle) }?.let { return it.second }
        return when (info?.category) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_NEWS -> AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.TOOLS
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.UTILITIES
            else -> if (info != null && info.flags and ApplicationInfo.FLAG_IS_GAME != 0) AppCategory.GAMES else AppCategory.UTILITIES
        }
    }
}
