package dev.nati.launcher.data

import android.content.ComponentName
import android.os.UserHandle

enum class ThemeId(val label: String) { MONOLITH("Monolith"), MIST("Mist"), DIAL("Dial") }

/** Drawer categories for the Monolith "categorised bottom drawer", in tab order. */
enum class AppCategory(val title: String) {
    SOCIAL("Social"),
    UTILITIES("Utilities"),
    GAMES("Games"),
    MEDIA("Media"),
    TOOLS("Tools"),
    CONTACTS("Contacts"),
    SETTINGS("Settings"),
}

data class AppEntry(
    /** Stable id: "package/class#userSerial". */
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val userSerial: Long,
    val category: AppCategory,
    val isWorkProfile: Boolean,
) {
    val packageName: String get() = component.packageName
}

enum class GestureAction(val label: String) {
    NONE("Nothing"),
    DRAWER("Open app drawer"),
    NOTIFICATIONS("Expand notifications"),
    SEARCH("Open search"),
    LOCK("Lock screen"),
    SETTINGS("Launcher settings"),
}

enum class ClockFormat(val label: String) { AUTO("Theme default"), H12("12-hour"), H24("24-hour") }

enum class AmbientMode(val label: String) { OFF("Off"), IDLE("After 30 s idle"), SCREENSAVER("As screensaver") }

/** Every user-assignable list of app slots. Values are app keys or bare package names (defaults). */
enum class SlotList(val label: String, val size: Int, val defaults: List<String>) {
    MONOLITH_DOCK(
        "Monolith dock", 6,
        listOf(
            "com.google.android.youtube", "com.netflix.mediaclient", "com.android.vending",
            "com.android.chrome", "com.google.android.apps.fitness", "com.android.settings",
        ),
    ),
    MIST_DOCK(
        "Mist dock", 6,
        listOf(
            "com.google.android.apps.messaging", "com.facebook.katana", "com.android.chrome",
            "com.spotify.music", "com.android.vending", "com.android.settings",
        ),
    ),
    MIST_SHORTCUTS(
        "Mist shortcuts", 3,
        listOf("com.facebook.katana", "com.twitter.android", "com.instagram.android"),
    ),
    DIAL_ORBIT(
        "Dial orbit", 14,
        listOf(
            "com.android.chrome", "com.google.android.youtube", "com.google.android.apps.photos",
            "com.google.android.gm", "com.google.android.apps.maps", "com.android.vending",
            "com.spotify.music", "com.google.android.dialer", "com.google.android.apps.messaging",
            "com.google.android.GoogleCamera", "com.google.android.calendar", "com.google.android.deskclock",
            "com.android.settings", "com.google.android.googlequicksearchbox",
        ),
    ),
    DIAL_WEDGES("Dial wedge shortcuts", 12, emptyList()),
    DIAL_FAVOURITES("Dial favourites", 20, emptyList()),
}

data class LauncherSettings(
    val theme: ThemeId = ThemeId.DIAL,
    val clockFormat: ClockFormat = ClockFormat.AUTO,
    val fahrenheit: Boolean = false,
    val manualCity: String = "",
    val southernHemisphere: Boolean = false,
    val swipeUp: GestureAction = GestureAction.DRAWER,
    val swipeDown: GestureAction = GestureAction.NOTIFICATIONS,
    val doubleTap: GestureAction = GestureAction.LOCK,
    val iconPack: String = "",
    val ambient: AmbientMode = AmbientMode.OFF,
    val hiddenApps: Set<String> = emptySet(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val slots: Map<SlotList, List<String>> = emptyMap(),
    val useSystemWallpaper: Boolean = false,
    /** Off: apps show their own coloured icons. On: flattened, tinted glyphs that follow the theme. */
    val themedIcons: Boolean = false,
    val monolithWallpaper: String = "",
    val mistWallpaper: String = "",
    val dialHub: String = "",
    val dialWedges: List<String> = emptyList(),
    val wedgeCount: Int = 9,
    /** App keys, most recently launched first. */
    val recentApps: List<String> = emptyList(),
    /** Search queries, most recent first. */
    val searchHistory: List<String> = emptyList(),
) {
    fun slot(list: SlotList): List<String> {
        val stored = slots[list].orEmpty()
        return List(list.size) { i -> stored.getOrNull(i) ?: list.defaults.getOrNull(i) ?: "" }
    }

    val monolithImage: String get() = monolithWallpaper.ifBlank { ImageStore.MOUNTAINS }
    val mistImage: String get() = mistWallpaper.ifBlank { ImageStore.FOREST }
    val hubImage: String get() = dialHub.ifBlank { ImageStore.FOREST }
    /** Empty wedges alternate the two bundled images; each wedge crops a different region. */
    fun wedgeImage(i: Int): String = dialWedges.getOrNull(i).orEmpty().ifBlank { if (i % 2 == 0) ImageStore.MOUNTAINS else ImageStore.FOREST }

    fun uses24h(themeDefault24h: Boolean): Boolean = when (clockFormat) {
        ClockFormat.AUTO -> themeDefault24h
        ClockFormat.H12 -> false
        ClockFormat.H24 -> true
    }
}
