package dev.nati.launcher.ui.components

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.AppEntry
import dev.nati.launcher.data.ContactHit
import dev.nati.launcher.system.SystemActions
import dev.nati.launcher.ui.theme.Fonts
import kotlinx.coroutines.delay

data class OverlayColors(val bg: Color, val fg: Color, val field: Color, val fieldText: Color, val disc: Color? = null, val glyph: Color = fg)

/** Ranks labels: prefix > word-prefix > substring > in-order subsequence. Returns -1 when no match. */
fun fuzzyScore(label: String, query: String): Int {
    if (query.isBlank()) return 0
    val l = label.lowercase()
    val q = query.trim().lowercase()
    if (l.startsWith(q)) return 1000 - l.length
    if (l.split(' ', '-', '_', '.').any { it.startsWith(q) }) return 800 - l.length
    val idx = l.indexOf(q)
    if (idx >= 0) return 600 - idx
    var li = 0
    var gaps = 0
    for (ch in q) {
        val found = l.indexOf(ch, li)
        if (found < 0) return -1
        gaps += found - li
        li = found + 1
    }
    return 300 - gaps
}

@Composable
fun SearchOverlay(colors: OverlayColors, initialQuery: String = "", onClose: () -> Unit) {
    val vm = LocalLauncher.current
    val context = LocalContext.current
    val view = LocalView.current
    val apps by vm.apps.collectAsState()
    var query by remember { mutableStateOf(initialQuery) }
    var contacts by remember { mutableStateOf<List<ContactHit>>(emptyList()) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val results: List<AppEntry> = remember(query, apps) {
        if (query.isBlank()) apps.take(0)
        else apps.map { it to fuzzyScore(it.label, query) }.filter { it.second >= 0 }.sortedByDescending { it.second }.take(8).map { it.first }
    }

    LaunchedEffect(Unit) {
        delay(60)
        focus.requestFocus()
        keyboard?.show()
    }
    LaunchedEffect(query) {
        delay(120)
        contacts = if (vm.contactsPermitted()) vm.searchContacts(query) else emptyList()
    }

    val settings by vm.settings.collectAsState()
    // Anything opened from a typed query counts as a search worth remembering.
    fun saveQuery() = vm.settingsRepo.recordSearch(query)

    fun webSearch() {
        if (query.isNotBlank()) { saveQuery(); SystemActions.webSearch(context, query) }
        onClose()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().height(50.dp).clip(CircleShape).background(colors.field).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack, "Close search", tint = colors.fieldText,
                modifier = Modifier.size(38.dp).clip(CircleShape).clickable { keyboard?.hide(); onClose() }.padding(10.dp),
            )
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Search apps, contacts, web", style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 13.sp, color = colors.fieldText.copy(alpha = 0.5f)))
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Fonts.Poppins, fontSize = 13.sp, color = colors.fieldText),
                    cursorBrush = SolidColor(colors.fieldText),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        val first = results.firstOrNull()
                        if (first != null) { saveQuery(); vm.launch(first, null, view); onClose() } else webSearch()
                    }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close, "Clear", tint = colors.fieldText,
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable { query = "" }.padding(10.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (query.isBlank() && settings.searchHistory.isNotEmpty()) {
                item(key = "history-header") {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Recent searches",
                            style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.fg.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Clear",
                            style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 13.sp, color = colors.fg.copy(alpha = 0.6f)),
                            modifier = Modifier.clip(CircleShape).clickable { vm.settingsRepo.clearSearchHistory() }.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                items(settings.searchHistory, key = { "history:$it" }) { past ->
                    ResultRow(
                        colors,
                        leading = { Icon(Icons.Rounded.History, null, tint = colors.fg, modifier = Modifier.size(36.dp).padding(7.dp)) },
                        title = past,
                        onClick = { query = past },
                        onLongClick = { vm.settingsRepo.removeSearch(past) },
                    )
                }
            }
            items(results, key = { it.key }) { app ->
                ResultRow(
                    colors,
                    leading = {
                        Box(
                            Modifier.size(36.dp).then(if (colors.disc != null && settings.themedIcons) Modifier.clip(CircleShape).background(colors.disc) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (settings.themedIcons) AppGlyph(app, if (colors.disc != null) 20.dp else 28.dp, colors.glyph)
                            else NativeAppIcon(app, 36.dp)
                        }
                    },
                    title = app.label,
                    subtitle = if (app.isWorkProfile) "Work" else null,
                    onClick = { saveQuery(); vm.launch(app, null, view); onClose() },
                    onLongClick = { vm.appMenu = app },
                )
            }
            items(contacts, key = { "contact:" + it.lookupUri }) { contact ->
                ResultRow(
                    colors,
                    leading = { Icon(Icons.Rounded.Person, null, tint = colors.fg, modifier = Modifier.size(36.dp).padding(6.dp)) },
                    title = contact.name,
                    subtitle = "Contact",
                    onClick = {
                        saveQuery()
                        SystemActions.open(context, Intent(Intent.ACTION_VIEW, contact.lookupUri))
                        onClose()
                    },
                )
            }
            if (query.isNotBlank()) {
                item(key = "web") {
                    ResultRow(
                        colors,
                        leading = { Icon(Icons.Rounded.Language, null, tint = colors.fg, modifier = Modifier.size(36.dp).padding(6.dp)) },
                        title = "Search web for “$query”",
                        onClick = ::webSearch,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultRow(
    colors: OverlayColors,
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .then(
                if (onLongClick != null) Modifier.combinedClickableCompat(onClick, onLongClick) else Modifier.clickable(onClick = onClick),
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 14.sp, color = colors.fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 10.sp, color = colors.fg.copy(alpha = 0.55f)))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: () -> Unit): Modifier =
    combinedClickable(onClick = onClick, onLongClick = onLongClick)
