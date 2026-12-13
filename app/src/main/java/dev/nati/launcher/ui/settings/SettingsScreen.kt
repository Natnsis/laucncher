package dev.nati.launcher.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.nati.launcher.data.AmbientMode
import dev.nati.launcher.data.ClockFormat
import dev.nati.launcher.data.GestureAction
import dev.nati.launcher.data.IconPackInfo
import dev.nati.launcher.data.SlotList
import dev.nati.launcher.data.ImageStore
import dev.nati.launcher.data.ImageTone
import dev.nati.launcher.data.LauncherTheme
import android.provider.Settings
import dev.nati.launcher.ui.components.ClockFace
import dev.nati.launcher.data.ClockStyle
import dev.nati.launcher.data.Wallpapers
import dev.nati.launcher.ui.components.UserImageBackground
import dev.nati.launcher.system.SystemActions
import dev.nati.launcher.ui.ImageTarget
import dev.nati.launcher.ui.SlotTarget
import dev.nati.launcher.ui.components.AppGlyph
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.theme.DialTokens
import dev.nati.launcher.ui.theme.Fonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class SettingsSection { THEME, IMAGES }

private val Bg = Color(0xFF111113)
private val Card = Color(0xFF1C1C1F)
private val Fg = Color(0xFFF2F2F2)
private val Dim = Fg.copy(alpha = 0.55f)
private val Accent = Color(0xFFF3D3C3)
private val title = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Fg)
private val section = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = Dim, letterSpacing = 1.5.sp)
private val body = TextStyle(fontFamily = Fonts.Poppins, fontSize = 14.sp, color = Fg)
private val caption = TextStyle(fontFamily = Fonts.Poppins, fontSize = 11.sp, color = Dim)

@Composable
fun SettingsScreen(initialSection: SettingsSection?, onClose: () -> Unit) {
    val vm = LocalLauncher.current
    val s by vm.settings.collectAsState()
    val allApps by vm.allApps.collectAsState()
    val repo = vm.settingsRepo
    val context = LocalContext.current
    val list = rememberLazyListState()

    var imageTarget by remember { mutableStateOf<ImageTarget?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val t = imageTarget
        if (uri != null && t != null) vm.importImage(t, uri)
        imageTarget = null
    }
    fun pick(t: ImageTarget) {
        imageTarget = t
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // Permission states refresh whenever we come back from a system settings page.
    var permTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        permTick++
        onPauseOrDispose { }
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permTick++
        vm.refreshWeather()
        vm.refreshCalendar()
    }
    val homeRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { permTick++ }

    var iconPacks by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }
    LaunchedEffect(Unit) { iconPacks = withContext(Dispatchers.IO) { vm.icons.installedIconPacks() } }

    LaunchedEffect(initialSection) {
        when (initialSection) {
            SettingsSection.THEME -> list.scrollToItem(1)
            SettingsSection.IMAGES -> list.scrollToItem(4)
            null -> Unit
        }
    }

    fun granted(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack, "Close settings", tint = Fg,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose).padding(10.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Launcher", style = title)
        }
        LazyColumn(state = list, modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 40.dp)) {
            // 0: default-home banner
            item {
                @Suppress("UNUSED_EXPRESSION") permTick
                if (!SystemActions.isDefaultHome(context)) {
                    Box(
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Accent).clickable { homeRole.launch(SystemActions.homeRoleIntent(context)) }.padding(16.dp),
                    ) {
                        Column {
                            Text("Set as default home app", style = body.copy(color = DialTokens.peachDeep, fontWeight = FontWeight.SemiBold))
                            Text("So the Home button and gestures bring you here.", style = caption.copy(color = DialTokens.peachDeep.copy(alpha = 0.8f)))
                        }
                    }
                }
            }
            // 1: theme
            item {
                Section("THEME")
                // Each theme is a wallpaper with colours drawn from it; three per row.
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LauncherTheme.entries.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { t -> ThemeTile(t, selected = s.theme == t, modifier = Modifier.weight(1f)) { repo.setTheme(t) } }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            item {
                Section("WALLPAPER")
                val custom = s.wallpaperOverride.isNotBlank()
                Card {
                    RadioRow("Theme's own wallpaper", s.wallpaperOverride == Wallpapers.THEME) { repo.setWallpaperOverride(Wallpapers.THEME) }
                    RadioRow(if (custom) "My image · change" else "Pick an image…", custom) { pick(ImageTarget.Wallpaper) }
                }
            }
            item {
                Section("CLOCK")
                // Home, the screensaver and the lock screen all use the chosen face.
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClockStyle.entries.forEach { c ->
                        ClockTile(c, selected = s.clockStyle == c, modifier = Modifier.weight(1f)) { repo.setClockStyle(c) }
                    }
                }
            }
            // 4: images
            item {
                Section("IMAGES")
                Card {
                    ImageRow("Dial hub", s.dialHub.isNotBlank(), { pick(ImageTarget.DialHub) }, { vm.clearImage(ImageTarget.DialHub) })
                    Text("Dial wedges", style = body, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                    WedgeGrid(s.wedgeCount, s.dialWedges, onPick = { pick(ImageTarget.DialWedge(it)) })
                    Text("Wedge count: ${s.wedgeCount}", style = caption, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                    Slider(
                        value = s.wedgeCount.toFloat(), onValueChange = { repo.setWedgeCount(it.toInt()) },
                        valueRange = 6f..12f, steps = 5,
                        colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Text(
                        "Tip: long-press the dial hub or a wedge on the home screen to change it in place.",
                        style = caption, modifier = Modifier.padding(16.dp),
                    )
                }
            }
            // 4: slots
            item {
                Section("DOCK & DIAL SLOTS")
                Card {
                    SlotList.entries.forEach { list ->
                        SlotGroup(list, vm.resolveSlots(list, s, allApps).let { resolved -> s.slot(list).mapIndexed { i, raw -> raw to resolved[i] } })
                    }
                }
            }
            // 5: weather & clock
            item {
                Section("WEATHER & CLOCK")
                Card {
                    var city by remember(s.manualCity) { mutableStateOf(s.manualCity) }
                    Column(Modifier.padding(16.dp)) {
                        Text("City", style = body)
                        Text("Leave empty to use your location", style = caption)
                        Spacer(Modifier.height(8.dp))
                        BasicTextField(
                            city, { city = it }, singleLine = true,
                            textStyle = body, cursorBrush = SolidColor(Fg),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { repo.setManualCity(city) }),
                            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF2A2A2E)).padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                        if (city != s.manualCity) {
                            Text("Save", style = body.copy(color = Accent), modifier = Modifier.padding(top = 8.dp).clickable { repo.setManualCity(city) })
                        }
                    }
                    ToggleRow("Fahrenheit", null, s.fahrenheit, repo::setFahrenheit)
                    ChoiceRow("Clock", ClockFormat.entries, s.clockFormat, { it.label }, repo::setClockFormat)
                }
            }
            // 6: gestures
            item {
                Section("GESTURES")
                Card {
                    ChoiceRow("Swipe up", GestureAction.entries, s.swipeUp, { it.label }, repo::setSwipeUp)
                    ChoiceRow("Swipe down", GestureAction.entries, s.swipeDown, { it.label }, repo::setSwipeDown)
                    ChoiceRow("Double-tap", GestureAction.entries, s.doubleTap, { it.label }, repo::setDoubleTap)
                }
            }
            // 7: icons
            item {
                Section("ICON PACK")
                Card {
                    ToggleRow("Themed icons", "Flatten app icons into glyphs tinted to the theme; off keeps each app's own icon", s.themedIcons, repo::setThemedIcons)
                    RadioRow("System icons", s.iconPack.isBlank()) { repo.setIconPack("") }
                    iconPacks.forEach { pack -> RadioRow(pack.label, s.iconPack == pack.packageName) { repo.setIconPack(pack.packageName) } }
                    if (iconPacks.isEmpty()) Text("No icon packs installed (ADW / Nova format).", style = caption, modifier = Modifier.padding(16.dp))
                }
            }
            // 8: ambient
            item {
                Section("AMBIENT MODE")
                Card {
                    AmbientMode.entries.forEach { m -> RadioRow(m.label, s.ambient == m) { repo.setAmbient(m) } }
                    if (s.ambient == AmbientMode.SCREENSAVER) {
                        ActionRow("Choose “Launcher” as screen saver", "Opens system screen saver settings") { SystemActions.openDreamSettings(context) }
                    }
                }
            }
            // 9: permissions
            item {
                Section("PERMISSIONS")
                @Suppress("UNUSED_EXPRESSION") permTick
                Card {
                    PermissionRow("Notification access", "Music widgets and controls", vm.mediaAccess()) { SystemActions.openNotificationAccess(context) }
                    PermissionRow("Location", "Local weather", granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                        askPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                    PermissionRow("Contacts", "Contacts in search", granted(Manifest.permission.READ_CONTACTS)) {
                        askPermission.launch(Manifest.permission.READ_CONTACTS)
                    }
                    PermissionRow("Accessibility", "Double-tap to lock", SystemActions.isLockServiceEnabled()) { SystemActions.openAccessibility(context) }
                    // The phone's lock screen takes the theme and clock while this is on.
                    PermissionRow("Display over other apps", "Lock screen in your theme and clock", Settings.canDrawOverlays(context)) {
                        SystemActions.openOverlayPermission(context)
                    }
                }
            }
            // 10: hidden apps
            item {
                Section("HIDDEN APPS")
                Card {
                    val hidden = allApps.filter { it.key in s.hiddenApps }
                    if (hidden.isEmpty()) Text("No hidden apps. Long-press any app to hide it.", style = caption, modifier = Modifier.padding(16.dp))
                    hidden.forEach { app ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppGlyph(app, 22.dp, Fg)
                            Spacer(Modifier.width(14.dp))
                            Text(app.label, style = body, modifier = Modifier.weight(1f))
                            Text("Unhide", style = body.copy(color = Accent), modifier = Modifier.clickable { vm.setHidden(app, false) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = section, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 10.dp))
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).padding(vertical = 6.dp)) {
        content()
    }
}

@Composable
private fun ToggleRow(label: String, sub: String?, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = body)
            if (sub != null) Text(sub, style = caption)
        }
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = DialTokens.peachDeep))
    }
}

@Composable
private fun ActionRow(label: String, sub: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(label, style = body.copy(color = Accent))
        if (sub != null) Text(sub, style = caption)
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(18.dp).clip(CircleShape).border(1.5.dp, if (selected) Accent else Dim, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Box(Modifier.size(9.dp).clip(CircleShape).background(Accent)) }
        Spacer(Modifier.width(14.dp))
        Text(label, style = body)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceRow(label: String, options: List<T>, selected: T, name: (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(label, style = body)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o ->
                val on = o == selected
                Text(
                    name(o),
                    style = caption.copy(color = if (on) DialTokens.peachDeep else Fg, fontSize = 12.sp),
                    modifier = Modifier.clip(CircleShape).background(if (on) Accent else Color.Transparent)
                        .border(BorderStroke(1.dp, if (on) Accent else Fg.copy(alpha = 0.25f)), CircleShape)
                        .clickable { onSelect(o) }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, sub: String, granted: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = body)
            Text(sub, style = caption)
        }
        Text(
            if (granted) "On" else "Grant",
            style = caption.copy(color = if (granted) DialTokens.peachDeep else Accent, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.clip(CircleShape).background(if (granted) Accent else Color.Transparent)
                .border(1.dp, Accent, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun ImageRow(label: String, set: Boolean, onPick: () -> Unit, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onPick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = body)
            Text(if (set) "Custom image" else "Placeholder", style = caption)
        }
        if (set) Text("Reset", style = caption.copy(color = Accent), modifier = Modifier.clickable(onClick = onClear).padding(8.dp))
        Text("Choose", style = caption.copy(color = Accent), modifier = Modifier.padding(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WedgeGrid(count: Int, paths: List<String>, onPick: (Int) -> Unit) {
    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val set = paths.getOrNull(i).orEmpty().isNotBlank()
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (set) Accent else Color(0xFF2A2A2E)).clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) { Text("${i + 1}", style = caption.copy(color = if (set) DialTokens.peachDeep else Fg)) }
        }
    }
}

@Composable
private fun SlotGroup(list: SlotList, slots: List<Pair<String, dev.nati.launcher.data.AppEntry?>>) {
    val vm = LocalLauncher.current
    var expanded by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(list.label, style = body)
                Text("${slots.count { it.second != null }} of ${list.size} assigned", style = caption)
            }
            Text(if (expanded) "Hide" else "Edit", style = caption.copy(color = Accent))
        }
        if (expanded) {
            slots.forEachIndexed { i, (_, app) ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.editSlot = SlotTarget(list, i) }.padding(start = 28.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${i + 1}", style = caption, modifier = Modifier.width(24.dp))
                    if (app != null) {
                        AppGlyph(app, 20.dp, Fg)
                        Spacer(Modifier.width(12.dp))
                        Text(app.label, style = body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    } else {
                        Text(
                            if (list == SlotList.DIAL_ORBIT || list == SlotList.DIAL_FAVOURITES) "Auto-filled" else "Empty",
                            style = caption, modifier = Modifier.weight(1f),
                        )
                    }
                    if (i > 0) Text("↑", style = body.copy(color = Dim), modifier = Modifier.clickable { vm.settingsRepo.moveSlot(list, i, i - 1) }.padding(horizontal = 10.dp))
                }
            }
        }
    }
}

/** Wallpaper preview with the theme's colours: a clock bar, a ring and an accent dot. */
@Composable
private fun ThemeTile(theme: LauncherTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ink = Color(theme.ink)
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.55f)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, if (selected) ink else Color(0xFF2E2E2E), RoundedCornerShape(14.dp))
                .background(Color(theme.bg)),
        ) {
            if (theme.image.isNotBlank()) {
                UserImageBackground(theme.image, ImageTone.ORIGINAL, maxSidePx = 480) {}
                Box(Modifier.fillMaxSize().background(Color(theme.bg).copy(alpha = theme.scrim)))
            }
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRoundRect(ink, Offset(w * 0.28f, h * 0.16f), Size(w * 0.44f, h * 0.06f), androidx.compose.ui.geometry.CornerRadius(h))
                drawCircle(ink, w * 0.3f, Offset(w / 2, h * 0.56f), style = Stroke(w * 0.035f))
                drawCircle(Color(theme.dim), w * 0.14f, Offset(w / 2, h * 0.56f))
                drawCircle(ink.copy(alpha = 0.6f), w * 0.07f, Offset(w / 2, h * 0.88f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(theme.label, style = caption.copy(color = if (selected) Fg else Dim, fontSize = 12.sp))
    }
}

/** The face at a glance, in the current theme's colours. */
@Composable
private fun ClockTile(style: ClockStyle, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, if (selected) DialTokens.peach else Color(0xFF2E2E2E), RoundedCornerShape(14.dp))
                .background(DialTokens.bg),
            contentAlignment = Alignment.Center,
        ) {
            ClockFace(style, 12, 52, DialTokens.peach, accent = DialTokens.peachDim, scale = if (style == ClockStyle.STACKED) 0.26f else 0.3f)
        }
        Spacer(Modifier.height(6.dp))
        Text(style.label, style = caption.copy(color = if (selected) Fg else Dim, fontSize = 12.sp))
    }
}
