package dev.nati.launcher.ui

import android.app.Application
import android.content.Context
import android.graphics.Rect
import android.net.Uri
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.nati.launcher.container
import dev.nati.launcher.data.AppCategory
import dev.nati.launcher.data.AppEntry
import dev.nati.launcher.data.CalendarEvent
import dev.nati.launcher.data.GestureAction
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.data.SlotList
import dev.nati.launcher.system.SystemActions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the slot editor sheet is editing. */
data class SlotTarget(val list: SlotList, val index: Int)

/** Image slots the user can fill through the photo picker. */
sealed interface ImageTarget {
    data object MonolithWallpaper : ImageTarget
    data object MistWallpaper : ImageTarget
    data object DialHub : ImageTarget
    data class DialWedge(val index: Int) : ImageTarget
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val c = application.container
    val icons = c.icons
    val images = c.images
    val settingsRepo = c.settings

    val settings: StateFlow<LauncherSettings> = c.settings.settings

    /** Every app with the user's category overrides applied (hidden apps included, for the settings list). */
    val allApps: StateFlow<List<AppEntry>> = combine(c.apps.apps, settings) { apps, s ->
        if (s.categoryOverrides.isEmpty()) apps
        else apps.map { a -> s.categoryOverrides[a.key]?.let { a.copy(category = it) } ?: a }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val apps: StateFlow<List<AppEntry>> = combine(allApps, settings) { apps, s ->
        if (s.hiddenApps.isEmpty()) apps else apps.filterNot { it.key in s.hiddenApps }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val media = c.media.state
    val battery = c.battery.state
    val now = c.clock.now
    val weather = c.weather.weather
    val nextEvent = MutableStateFlow<CalendarEvent?>(null)

    // ---- overlay state ----
    var drawerOpen by mutableStateOf(false)
    var searchOpen by mutableStateOf(false)
    var settingsOpen by mutableStateOf(false)
    var homeMenuOpen by mutableStateOf(false)
    var editSlot by mutableStateOf<SlotTarget?>(null)
    var appMenu by mutableStateOf<AppEntry?>(null)
    var ambientVisible by mutableStateOf(false)
    var visible by mutableStateOf(true)
    /** Dial: whether the icon orbit is out (tap the hub to retract it). */
    var orbitExpanded by mutableStateOf(true)
    /** Set by the dial on every touch-down: true when the gesture began on the wheel, so home swipes ignore it. */
    var wheelTouched = false

    /** Bumped whenever HOME is pressed while already home; themes reset pagers and the dial on change. */
    var homeResets by mutableIntStateOf(0)
        private set
    /** Bumped on every return to the launcher, drives the "return home" scale-in. */
    var returns by mutableIntStateOf(0)
        private set
    /** Bumped to run the fade-to-black lock sequence in the root. */
    var lockRequests by mutableIntStateOf(0)
        private set
    var lastInteraction by mutableLongStateOf(System.currentTimeMillis())

    init {
        viewModelScope.launch {
            settings.distinctUntilChangedBy { it.iconPack }.collect { c.icons.setIconPack(it.iconPack) }
        }
    }

    fun onResume() {
        visible = true
        orbitExpanded = true
        returns++
        c.clock.refresh()
        c.media.refresh()
        c.weather.refreshIfStale()
        viewModelScope.launch { nextEvent.value = c.calendar.nextEvent() }
    }

    fun onStop() { visible = false }

    fun onHomePressed() {
        searchOpen = false
        drawerOpen = false
        settingsOpen = false
        homeMenuOpen = false
        editSlot = null
        appMenu = null
        ambientVisible = false
        homeResets++
    }

    fun touch() {
        lastInteraction = System.currentTimeMillis()
        if (ambientVisible) ambientVisible = false
    }

    fun launch(app: AppEntry, bounds: Rect?, view: View?) {
        c.apps.launch(app, bounds, view)
        c.settings.recordLaunch(app.key)
    }
    fun openAppInfo(app: AppEntry) = c.apps.openAppInfo(app)
    fun uninstall(app: AppEntry) = c.apps.uninstall(app)
    fun setHidden(app: AppEntry, hidden: Boolean) = c.settings.setHidden(app.key, hidden)
    fun setCategory(app: AppEntry, category: AppCategory) = c.settings.setCategory(app.key, category)

    fun resolveSlots(list: SlotList, s: LauncherSettings, apps: List<AppEntry>): List<AppEntry?> =
        s.slot(list).map { c.apps.resolveSlot(it, apps) }

    fun assignSlot(target: SlotTarget, app: AppEntry?) = c.settings.setSlot(target.list, target.index, app?.key ?: "")

    fun playPause() = c.media.playPause()
    fun nextTrack() = c.media.next()
    fun previousTrack() = c.media.previous()
    fun openPlayer() = c.media.openPlayer()
    fun mediaAccess() = c.media.hasAccess()

    fun refreshWeather() = viewModelScope.launch { c.weather.refresh(force = true) }
    fun refreshCalendar() = viewModelScope.launch { nextEvent.value = c.calendar.nextEvent() }

    suspend fun searchContacts(q: String) = c.contacts.search(q)
    fun contactsPermitted() = c.contacts.hasPermission()
    fun calendarPermitted() = c.calendar.hasPermission()

    fun importImage(target: ImageTarget, uri: Uri) = viewModelScope.launch {
        val name = when (target) {
            ImageTarget.MonolithWallpaper -> "monolith_wallpaper"
            ImageTarget.MistWallpaper -> "mist_wallpaper"
            ImageTarget.DialHub -> "dial_hub"
            is ImageTarget.DialWedge -> "dial_wedge_${target.index}"
        }
        val path = c.images.import(uri, name) ?: return@launch
        when (target) {
            ImageTarget.MonolithWallpaper -> c.settings.setMonolithWallpaper(path)
            ImageTarget.MistWallpaper -> c.settings.setMistWallpaper(path)
            ImageTarget.DialHub -> c.settings.setDialHub(path)
            is ImageTarget.DialWedge -> c.settings.setDialWedge(target.index, path)
        }
    }

    fun clearImage(target: ImageTarget) = when (target) {
        ImageTarget.MonolithWallpaper -> c.settings.setMonolithWallpaper("")
        ImageTarget.MistWallpaper -> c.settings.setMistWallpaper("")
        ImageTarget.DialHub -> c.settings.setDialHub("")
        is ImageTarget.DialWedge -> c.settings.setDialWedge(target.index, "")
    }

    fun perform(action: GestureAction, context: Context) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.DRAWER -> drawerOpen = true
            GestureAction.NOTIFICATIONS -> SystemActions.expandNotifications(context)
            GestureAction.SEARCH -> searchOpen = true
            GestureAction.LOCK -> lockRequests++
            GestureAction.SETTINGS -> settingsOpen = true
        }
    }
}
