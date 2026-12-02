package dev.nati.launcher.ui.monolith

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.spring
import dev.nati.launcher.data.AppCategory
import dev.nati.launcher.ui.components.AppIconButton
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.swipeDownToClose
import dev.nati.launcher.ui.theme.Fonts
import dev.nati.launcher.ui.theme.MonolithTokens
import kotlinx.coroutines.launch

private fun AppCategory.icon(): ImageVector = when (this) {
    AppCategory.SOCIAL -> Icons.Outlined.ChatBubbleOutline
    AppCategory.UTILITIES -> Icons.Outlined.Hub
    AppCategory.GAMES -> Icons.Outlined.SportsEsports
    AppCategory.MEDIA -> Icons.Outlined.Image
    AppCategory.TOOLS -> Icons.Outlined.Category
    AppCategory.CONTACTS -> Icons.Outlined.PeopleOutline
    AppCategory.SETTINGS -> Icons.Outlined.Settings
}

/** Bottom-anchored drawer: per-category pages over a 7-tab bar, 6-column grid growing upward. */
@Composable
fun MonolithDrawer(onClose: () -> Unit) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    val categories = AppCategory.entries
    val byCategory = remember(apps) { apps.groupBy { it.category } }
    val pager = rememberPagerState(initialPage = 0) { categories.size }
    val scope = rememberCoroutineScope()
    val ink = MonolithTokens.inkLight

    // Open on the first tab that has apps so the drawer never starts empty.
    val firstFilled = categories.indexOfFirst { !byCategory[it].isNullOrEmpty() }.coerceAtLeast(0)
    LaunchedEffect(vm.homeResets, firstFilled) { pager.scrollToPage(firstFilled) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MonolithTokens.drawerBg.copy(alpha = 0.96f))
            .swipeDownToClose(onClose)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val cellW = (maxWidth - 48.dp) / 4
        Column(Modifier.fillMaxSize().padding(bottom = 16.dp)) {
            HorizontalPager(
                state = pager,
                flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = spring(0.8f, 400f)),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                val category = categories[page]
                val list = byCategory[category].orEmpty()
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            category.title,
                            style = TextStyle(fontFamily = Fonts.SairaSemiCondensed, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, color = ink),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.Search, "Search", tint = ink.copy(alpha = 0.8f), modifier = Modifier.size(28.dp).clickable { vm.searchOpen = true })
                        Spacer(Modifier.width(16.dp))
                        Icon(Icons.Rounded.MoreVert, "Launcher settings", tint = ink.copy(alpha = 0.8f), modifier = Modifier.size(28.dp).clickable { vm.settingsOpen = true })
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        if (list.isEmpty()) {
                            Text(
                                "Nothing here yet. Long-press an app in another tab to move it.",
                                style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 9.sp, color = ink.copy(alpha = 0.5f)),
                            )
                        }
                        list.chunked(4).forEach { row ->
                            Row {
                                row.forEach { app ->
                                    Box(Modifier.width(cellW), contentAlignment = Alignment.TopCenter) {
                                        AppIconButton(
                                            app, glyphSize = 47.dp, tint = ink,
                                            label = app.label,
                                            labelStyle = TextStyle(fontFamily = Fonts.Poppins, fontSize = 11.sp, color = ink.copy(alpha = 0.7f)),
                                            labelWidth = cellW - 4.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            // Tab bar with an underline that tracks the pager position.
            Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 24.dp)) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    categories.forEachIndexed { i, cat ->
                        val active = pager.currentPage == i
                        Box(
                            Modifier.width(cellW * 6 / categories.size).fillMaxSize().clip(CircleShape).clickable {
                                scope.launch { pager.animateScrollToPage(i, animationSpec = spring(0.8f, 400f)) }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(cat.icon(), cat.title, tint = ink.copy(alpha = if (active) 1f else 0.7f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
                val tabW = cellW * 6 / categories.size
                val pos = pager.currentPage + pager.currentPageOffsetFraction
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = tabW * pos + (tabW - 18.dp) / 2, y = (-4).dp)
                        .size(18.dp, 2.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
        }
    }
}
