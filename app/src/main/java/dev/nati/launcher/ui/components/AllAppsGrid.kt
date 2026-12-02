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

/** Top-anchored, alphabetical, vertically scrolling grid (Mist all-apps, Dial round grid). */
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
                Icon(Icons.Rounded.Search, "Search", tint = style.ink, modifier = Modifier.size(28.dp).clickable { vm.searchOpen = true })
                Spacer(Modifier.width(16.dp))
                Icon(Icons.Rounded.MoreVert, "Launcher settings", tint = style.ink, modifier = Modifier.size(28.dp).clickable { vm.settingsOpen = true })
            }
            Spacer(Modifier.height(18.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(style.columns),
                state = grid,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                modifier = Modifier.weight(1f).navigationBarsPadding(),
            ) {
                items(apps, key = { it.key }) { app ->
                    Box(Modifier.height(style.rowHeight), contentAlignment = Alignment.TopCenter) {
                        AppIconButton(
                            app,
                            glyphSize = style.glyphSize,
                            tint = style.glyphTint,
                            disc = style.disc,
                            discSize = style.discSize,
                            label = app.label,
                            labelStyle = TextStyle(fontFamily = style.labelFont, fontSize = style.labelSize, color = style.ink.copy(alpha = 0.8f)),
                            labelWidth = 56.dp,
                        )
                    }
                }
            }
        }
        if (style.particles) ParticleLayer(running = vm.visible && !LocalReduceMotion.current, alpha = 0.5f)
    }
}
