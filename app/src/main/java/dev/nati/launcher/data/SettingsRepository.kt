package dev.nati.launcher.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore(name = "launcher_settings")

const val RECENT_APPS_MAX = 16
const val SEARCH_HISTORY_MAX = 6

class SettingsRepository(private val context: Context, private val scope: CoroutineScope) {

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val clockFormat = stringPreferencesKey("clock_format")
        val fahrenheit = booleanPreferencesKey("fahrenheit")
        val manualCity = stringPreferencesKey("manual_city")
        val southern = booleanPreferencesKey("southern_hemisphere")
        val swipeUp = stringPreferencesKey("gesture_swipe_up")
        val swipeDown = stringPreferencesKey("gesture_swipe_down")
        val doubleTap = stringPreferencesKey("gesture_double_tap")
        val iconPack = stringPreferencesKey("icon_pack")
        val ambient = stringPreferencesKey("ambient")
        val hidden = stringSetPreferencesKey("hidden_apps")
        val categories = stringSetPreferencesKey("category_overrides")
        val systemWallpaper = booleanPreferencesKey("system_wallpaper")
        val themedIcons = booleanPreferencesKey("themed_icons")
        val monolithWallpaper = stringPreferencesKey("monolith_wallpaper")
        val mistWallpaper = stringPreferencesKey("mist_wallpaper")
        val dialHub = stringPreferencesKey("dial_hub")
        val dialWedges = stringPreferencesKey("dial_wedges")
        val wedgeCount = intPreferencesKey("wedge_count")
        val recentApps = stringPreferencesKey("recent_apps")
        val searchHistory = stringPreferencesKey("search_history")
        fun slot(list: SlotList) = stringPreferencesKey("slot_${list.name.lowercase()}")
    }

    val settings: StateFlow<LauncherSettings> = context.dataStore.data
        .map(::parse)
        .stateIn(scope, SharingStarted.Eagerly, LauncherSettings())

    private fun parse(p: Preferences) = LauncherSettings(
        theme = p[Keys.theme].toEnum(ThemeId.DIAL),
        clockFormat = p[Keys.clockFormat].toEnum(ClockFormat.AUTO),
        fahrenheit = p[Keys.fahrenheit] ?: false,
        manualCity = p[Keys.manualCity].orEmpty(),
        southernHemisphere = p[Keys.southern] ?: false,
        swipeUp = p[Keys.swipeUp].toEnum(GestureAction.DRAWER),
        swipeDown = p[Keys.swipeDown].toEnum(GestureAction.NOTIFICATIONS),
        doubleTap = p[Keys.doubleTap].toEnum(GestureAction.LOCK),
        iconPack = p[Keys.iconPack].orEmpty(),
        ambient = p[Keys.ambient].toEnum(AmbientMode.OFF),
        hiddenApps = p[Keys.hidden].orEmpty(),
        categoryOverrides = p[Keys.categories].orEmpty().mapNotNull { entry ->
            val (key, cat) = entry.split('|', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
            runCatching { key to AppCategory.valueOf(cat) }.getOrNull()
        }.toMap(),
        slots = SlotList.entries.associateWith { list -> p[Keys.slot(list)]?.split('\n').orEmpty() },
        useSystemWallpaper = p[Keys.systemWallpaper] ?: false,
        themedIcons = p[Keys.themedIcons] ?: false,
        monolithWallpaper = p[Keys.monolithWallpaper].orEmpty(),
        mistWallpaper = p[Keys.mistWallpaper].orEmpty(),
        dialHub = p[Keys.dialHub].orEmpty(),
        dialWedges = p[Keys.dialWedges]?.split('\n').orEmpty(),
        wedgeCount = (p[Keys.wedgeCount] ?: 9).coerceIn(6, 12),
        recentApps = p[Keys.recentApps]?.split('\n')?.filter { it.isNotBlank() }.orEmpty(),
        searchHistory = p[Keys.searchHistory]?.split('\n')?.filter { it.isNotBlank() }.orEmpty(),
    )

    private fun update(block: (MutablePreferences) -> Unit) {
        scope.launch { context.dataStore.edit { block(it) } }
    }

    fun setTheme(theme: ThemeId) = update { it[Keys.theme] = theme.name }

    /** Moves [key] to the front of the recent list (kept to [RECENT_APPS_MAX]). */
    fun recordLaunch(key: String) = update { p ->
        val list = p[Keys.recentApps]?.split('\n').orEmpty().filter { it.isNotBlank() && it != key }
        p[Keys.recentApps] = (listOf(key) + list).take(RECENT_APPS_MAX).joinToString("\n")
    }

    /** Moves [query] to the front of the search history (kept to [SEARCH_HISTORY_MAX]). */
    fun recordSearch(query: String) {
        val q = query.trim().replace('\n', ' ')
        if (q.isEmpty()) return
        update { p ->
            val list = p[Keys.searchHistory]?.split('\n').orEmpty().filter { it.isNotBlank() && !it.equals(q, ignoreCase = true) }
            p[Keys.searchHistory] = (listOf(q) + list).take(SEARCH_HISTORY_MAX).joinToString("\n")
        }
    }

    fun removeSearch(query: String) = update { p ->
        p[Keys.searchHistory] = p[Keys.searchHistory]?.split('\n').orEmpty().filter { it.isNotBlank() && it != query }.joinToString("\n")
    }

    fun clearSearchHistory() = update { it.remove(Keys.searchHistory) }
    fun setClockFormat(f: ClockFormat) = update { it[Keys.clockFormat] = f.name }
    fun setFahrenheit(v: Boolean) = update { it[Keys.fahrenheit] = v }
    fun setManualCity(city: String) = update { it[Keys.manualCity] = city.trim() }
    fun setSouthernHemisphere(v: Boolean) = update { it[Keys.southern] = v }
    fun setSwipeUp(a: GestureAction) = update { it[Keys.swipeUp] = a.name }
    fun setSwipeDown(a: GestureAction) = update { it[Keys.swipeDown] = a.name }
    fun setDoubleTap(a: GestureAction) = update { it[Keys.doubleTap] = a.name }
    fun setIconPack(pkg: String) = update { it[Keys.iconPack] = pkg }
    fun setAmbient(m: AmbientMode) = update { it[Keys.ambient] = m.name }
    fun setUseSystemWallpaper(v: Boolean) = update { it[Keys.systemWallpaper] = v }
    fun setThemedIcons(v: Boolean) = update { it[Keys.themedIcons] = v }
    fun setMonolithWallpaper(path: String) = update { it[Keys.monolithWallpaper] = path }
    fun setMistWallpaper(path: String) = update { it[Keys.mistWallpaper] = path }
    fun setDialHub(path: String) = update { it[Keys.dialHub] = path }
    fun setWedgeCount(n: Int) = update { it[Keys.wedgeCount] = n.coerceIn(6, 12) }

    fun setDialWedge(index: Int, path: String) = update {
        val list = it[Keys.dialWedges]?.split('\n')?.toMutableList() ?: mutableListOf()
        while (list.size <= index) list += ""
        list[index] = path
        it[Keys.dialWedges] = list.joinToString("\n")
    }

    fun setHidden(appKey: String, hidden: Boolean) = update {
        val set = it[Keys.hidden].orEmpty()
        it[Keys.hidden] = if (hidden) set + appKey else set - appKey
    }

    fun setCategory(appKey: String, category: AppCategory) = update {
        val set = it[Keys.categories].orEmpty().filterNot { e -> e.startsWith("$appKey|") }
        it[Keys.categories] = (set + "$appKey|${category.name}").toSet()
    }

    fun setSlot(list: SlotList, index: Int, value: String) = update {
        val current = settings.value.slot(list).toMutableList()
        if (index in current.indices) current[index] = value
        it[Keys.slot(list)] = current.joinToString("\n")
    }

    fun moveSlot(list: SlotList, from: Int, to: Int) = update {
        val current = settings.value.slot(list).toMutableList()
        if (from !in current.indices || to !in current.indices) return@update
        current.add(to, current.removeAt(from))
        it[Keys.slot(list)] = current.joinToString("\n")
    }

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        this?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default
}
