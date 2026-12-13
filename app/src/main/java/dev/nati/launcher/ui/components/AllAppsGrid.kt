package dev.nati.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.nati.launcher.data.AppEntry
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.ui.theme.Fonts

data class GridDrawerStyle(
    val background: Color,
    val ink: Color,
    val columns: Int,
    val glyphSize: Dp,
    val labelSize: TextUnit,
    val labelFont: androidx.compose.ui.text.font.FontFamily,
    val disc: Color? = null,
    val discSize: Dp = glyphSize,
    val glyphTint: Color = ink,
    val rowHeight: Dp = 64.dp,
    val particles: Boolean = false,
)

/** The app list: search field, recent apps, then every app alphabetically in a scrolling grid. */
@Composable
fun AllAppsGridDrawer(style: GridDrawerStyle, onClose: () -> Unit) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    val grid = rememberLazyGridState()
    LaunchedEffect(vm.homeResets) { grid.scrollToItem(0) }

    Box(Modifier.fillMaxSize().background(style.background).swipeDownToClose(onClose)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "All apps",
                    style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = style.ink),
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Rounded.MoreVert, "Launcher settings", tint = style.ink, modifier = Modifier.size(28.dp).clickable { vm.settingsOpen = true })
            }
            Spacer(Modifier.height(16.dp))
            // Search field: opens the search overlay (with its recent searches).
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(style.ink.copy(alpha = 0.1f))
                    .clickable { vm.searchOpen = true }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = style.ink.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text("Search apps", style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 15.sp, color = style.ink.copy(alpha = 0.6f)))
            }
            Spacer(Modifier.height(12.dp))
            val settings by vm.settings.collectAsState()
            // Two rows of the most recently launched apps that are still installed and visible.
            val recents = remember(settings.recentApps, apps) {
                val byKey = apps.associateBy { it.key }
                settings.recentApps.mapNotNull { byKey[it] }.take(style.columns * 2)
            }
            val sectionStyle = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = style.ink.copy(alpha = 0.55f))
            LazyVerticalGrid(
                columns = GridCells.Fixed(style.columns),
                state = grid,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                modifier = Modifier.weight(1f).navigationBarsPadding(),
            ) {
                if (recents.isNotEmpty()) {
                    item(key = "recent-header", span = { GridItemSpan(maxLineSpan) }) {
                        Text("Recent", style = sectionStyle, modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 10.dp))
                    }
                    items(recents, key = { "recent:" + it.key }) { app -> GridApp(app, style) }
                    item(key = "all-header", span = { GridItemSpan(maxLineSpan) }) {
                        Text("All apps", style = sectionStyle, modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 10.dp))
                    }
                }
                items(apps, key = { it.key }) { app -> GridApp(app, style) }
            }
        }
        if (style.particles) ParticleLayer(running = vm.visible && !LocalReduceMotion.current, alpha = 0.5f)
    }
}

@Composable
private fun GridApp(app: AppEntry, style: GridDrawerStyle) {
    Box(Modifier.height(style.rowHeight), contentAlignment = Alignment.TopCenter) {
        AppIconButton(
            app,
            glyphSize = style.glyphSize,
            tint = style.glyphTint,
            disc = style.disc,
            discSize = style.discSize,
            label = app.label,
            labelStyle = TextStyle(fontFamily = style.labelFont, fontSize = style.labelSize, color = style.ink.copy(alpha = 0.85f)),
            // No fixed width: the label uses the whole cell before ellipsizing.
        )
    }
}
