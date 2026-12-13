package dev.nati.launcher.data

import android.content.ComponentName
import android.os.UserHandle

/**
 * A theme is a wallpaper plus colours drawn from it; every colour in the UI derives from the active
 * theme, so switching recolours the whole launcher live. Colours are ARGB.
 *
 * @param image bundled wallpaper ("res:<drawable>"), or "" for a plain background.
 * @param scrim how much of [bg] lies over the wallpaper so the clock and wheel stay readable.
 */
enum class LauncherTheme(
    val label: String,
    val image: String,
    val scrim: Float,
    val bg: Long,
    val ink: Long,
    val dim: Long,
    val deep: Long,
    val surface: Long,
    val search: Long,
) {
    CLASSIC("Classic", "", 0f, 0xFF000000, 0xFFF5F5F5, 0xFF8E8E8E, 0xFF1C1C1C, 0xFF1C1C1E, 0xFFEDEDED),
    // Birds over city towers: cool slate with cream cloud-light.
    FLIGHT("Flight", "res:wall_flight", 0.45f, 0xFF101413, 0xFFEDE9DA, 0xFF8E948C, 0xFF20262A, 0xFF1A201F, 0xFFE6E2D2),
    // Clover on old paper: deep wood green with parchment ink.
    CLOVER("Clover", "res:wall_clover", 0.5f, 0xFF161A13, 0xFFF2E3B6, 0xFFA39E7A, 0xFF2E3A22, 0xFF20251B, 0xFFF0E0AE),
    // Green Fuji print: forest green with pale mint.
    FUJI("Fuji", "res:wall_fuji", 0.5f, 0xFF0F1C12, 0xFFE4F1D3, 0xFF91B086, 0xFF1F3A22, 0xFF17291A, 0xFFD9EBC6),
    // Paris after rain: sepia ink on warm paper-grey.
    PARIS("Paris", "res:wall_paris", 0.55f, 0xFF141210, 0xFFEDE5D3, 0xFF9C9484, 0xFF2C2720, 0xFF1E1B17, 0xFFE7DFCB),
    // Tangled wires and red signals: dusk umber with a red-glow accent.
    SIGNAL("Signal", "res:wall_signal", 0.4f, 0xFF131110, 0xFFF3C7B6, 0xFFA08B80, 0xFF3D221E, 0xFF1E1816, 0xFFF1D0C3),
    // Blue lotus on newsprint: indigo ink on rice paper.
    INDIGO("Indigo", "res:wall_indigo", 0.55f, 0xFF0D1322, 0xFFDCE5F4, 0xFF8A98B5, 0xFF1E2C50, 0xFF141C30, 0xFFD5DEF0),
    // White lily on black: near-black with silver-blue.
    LILY("Lily", "res:wall_lily", 0.25f, 0xFF050608, 0xFFE4EAF6, 0xFF8A93A8, 0xFF1A2032, 0xFF10131A, 0xFFDDE5F4),
    // Glowing lotus pond: midnight blue with electric-blue ink.
    LOTUS("Lotus", "res:wall_lotus", 0.3f, 0xFF050A1A, 0xFFC6D6FF, 0xFF7186C0, 0xFF13224F, 0xFF0C142C, 0xFFC9D7FC),
    // Blue blossoms over night temples: navy with frosted blue.
    BLOSSOM("Blossom", "res:wall_blossom", 0.35f, 0xFF0A0F20, 0xFFC2D8FF, 0xFF7F90B4, 0xFF1A2650, 0xFF111934, 0xFFC7DAFA),
}

/** Clock faces, shared by home, the screensaver and the lock screen. */
enum class ClockStyle(val label: String) {
    DIAL("Dial"),
    ROUNDED("Rounded"),
    STACKED("Stacked"),
    TALL("Tall"),
}

/** Wallpaper override values; anything else stored is a picked image's path. */
object Wallpapers {
    /** Use the theme's own wallpaper. */
    const val THEME = ""
}

/** App categories (auto-detected, user-overridable from the app menu). */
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
    val theme: LauncherTheme = LauncherTheme.CLASSIC,
    /** [Wallpapers.THEME] or a picked image path. */
    val wallpaperOverride: String = Wallpapers.THEME,
    val clockFormat: ClockFormat = ClockFormat.AUTO,
    val fahrenheit: Boolean = false,
    val manualCity: String = "",
    val swipeUp: GestureAction = GestureAction.DRAWER,
    val swipeDown: GestureAction = GestureAction.NOTIFICATIONS,
    val doubleTap: GestureAction = GestureAction.LOCK,
    val iconPack: String = "",
    val ambient: AmbientMode = AmbientMode.OFF,
    val hiddenApps: Set<String> = emptySet(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val slots: Map<SlotList, List<String>> = emptyMap(),
    /** Off: apps show their own coloured icons. On: flattened, tinted glyphs that follow the theme. */
    val themedIcons: Boolean = false,
    val clockStyle: ClockStyle = ClockStyle.DIAL,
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

    /** What the home background shows: the override, else the theme's image ("" = plain colour). */
    val wallpaper: String get() = wallpaperOverride.ifBlank { theme.image }
    /** Unset hub / wedges show the theme's wallpaper (or the bundled images for Classic). */
    val hubImage: String get() = dialHub.ifBlank { theme.image.ifBlank { ImageStore.FOREST } }
    /** Empty wedges crop regions of the theme image; Classic alternates the two bundled images. */
    fun wedgeImage(i: Int): String = dialWedges.getOrNull(i).orEmpty().ifBlank {
        theme.image.ifBlank { if (i % 2 == 0) ImageStore.MOUNTAINS else ImageStore.FOREST }
    }

    fun uses24h(themeDefault24h: Boolean): Boolean = when (clockFormat) {
        ClockFormat.AUTO -> themeDefault24h
        ClockFormat.H12 -> false
        ClockFormat.H24 -> true
    }
}
