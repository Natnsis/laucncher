package dev.nati.launcher.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.AppCategory
import dev.nati.launcher.data.AppEntry
import dev.nati.launcher.ui.SlotTarget
import dev.nati.launcher.ui.theme.Fonts

private val SheetBg = Color(0xFF1C1C1E)
private val SheetFg = Color(0xFFF2F2F2)
private val body = TextStyle(fontFamily = Fonts.Poppins, fontSize = 14.sp, color = SheetFg)
private val caption = TextStyle(fontFamily = Fonts.Poppins, fontSize = 11.sp, color = SheetFg.copy(alpha = 0.6f))

/** Bottom sheet to pick an app for a dock / orbit / favourites slot. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSlotSheet(target: SlotTarget, onDismiss: () -> Unit) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, apps) {
        if (query.isBlank()) apps else apps.filter { fuzzyScore(it.label, query) >= 0 }.sortedByDescending { fuzzyScore(it.label, query) }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetBg,
        contentColor = SheetFg,
    ) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            Text("${target.list.label} · slot ${target.index + 1}", style = body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 16.sp))
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(Color(0xFF2C2C2E)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = SheetFg.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Find an app", style = caption.copy(fontSize = 13.sp))
                    BasicTextField(query, { query = it }, singleLine = true, textStyle = body.copy(fontSize = 13.sp), cursorBrush = SolidColor(SheetFg), modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(8.dp))
            SheetAction(Icons.Outlined.RemoveCircleOutline, "Leave empty") { vm.assignSlot(target, null); onDismiss() }
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(filtered, key = { it.key }) { app ->
                    Row(
                        Modifier.fillMaxWidth().clip(CircleShape).clickable { vm.assignSlot(target, app); onDismiss() }.padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppGlyph(app, 24.dp, SheetFg)
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, style = body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Long-press menu for an app: info, move category, hide, uninstall. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppMenuSheet(app: AppEntry, showCategories: Boolean, onDismiss: () -> Unit) {
    val vm = LocalLauncher.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SheetBg, contentColor = SheetFg) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppGlyph(app, 32.dp, SheetFg)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(app.label, style = body.copy(fontSize = 16.sp))
                    Text(app.packageName, style = caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (showCategories) {
                Text("Move to…", style = caption)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppCategory.entries.forEach { cat ->
                        val selected = cat == app.category
                        Text(
                            cat.title,
                            style = caption.copy(color = if (selected) Color.Black else SheetFg, fontSize = 12.sp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) SheetFg else Color.Transparent)
                                .border(1.dp, SheetFg.copy(alpha = 0.3f), CircleShape)
                                .clickable { vm.setCategory(app, cat); onDismiss() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            SheetAction(Icons.Outlined.Info, "App info") { vm.openAppInfo(app); onDismiss() }
            SheetAction(Icons.Outlined.VisibilityOff, "Hide from launcher") { vm.setHidden(app, true); onDismiss() }
            SheetAction(Icons.Outlined.Delete, "Uninstall") { vm.uninstall(app); onDismiss() }
            Spacer(Modifier.height(12.dp))
        }
    }
}

enum class HomeMenuChoice { WALLPAPER, THEME, SETTINGS }

/** Long-press on empty home: Wallpaper / Theme / Launcher settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeMenuSheet(onChoice: (HomeMenuChoice) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SheetBg, contentColor = SheetFg) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            SheetAction(Icons.Outlined.Wallpaper, "Wallpaper") { onChoice(HomeMenuChoice.WALLPAPER) }
            SheetAction(Icons.Outlined.Palette, "Theme") { onChoice(HomeMenuChoice.THEME) }
            SheetAction(Icons.Outlined.Settings, "Launcher settings") { onChoice(HomeMenuChoice.SETTINGS) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = SheetFg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = body)
    }
}
