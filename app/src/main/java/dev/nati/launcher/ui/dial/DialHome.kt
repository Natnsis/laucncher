package dev.nati.launcher.ui.dial

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ImageNotSupported
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.AppEntry
import dev.nati.launcher.data.ImageTone
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.data.SlotList
import dev.nati.launcher.ui.ImageTarget
import dev.nati.launcher.ui.SlotTarget
import dev.nati.launcher.ui.components.AllAppsGridDrawer
import dev.nati.launcher.ui.components.AppIconButton
import dev.nati.launcher.ui.components.GridDrawerStyle
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.weekdayShort
import dev.nati.launcher.ui.theme.DialTokens
import dev.nati.launcher.ui.theme.Fonts

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialHome(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    val pager = rememberPagerState { 2 }
    val rotation = remember { Animatable(0f) }
    var wedgeMenu by remember { mutableStateOf<Int?>(null) }
    var imageTarget by remember { mutableStateOf<ImageTarget?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = imageTarget
        if (uri != null && target != null) vm.importImage(target, uri)
        imageTarget = null
    }
    fun pick(target: ImageTarget) {
        imageTarget = target
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LaunchedEffect(vm.homeResets) {
        if (vm.homeResets > 0) {
            pager.animateScrollToPage(0)
            rotation.animateTo(0f, spring(0.7f, 300f))
        }
    }

    // Orbit: assigned slots first; empty / uninstalled slots are filled from the remaining apps.
    val orbit = remember(settings, apps) {
        val resolved = vm.resolveSlots(SlotList.DIAL_ORBIT, settings, apps)
        val used = resolved.filterNotNull().map { it.key }.toMutableSet()
        val spare = apps.filter { it.key !in used }.iterator()
        resolved.mapIndexedNotNull { i, app ->
            val a = app ?: (if (spare.hasNext()) spare.next() else null)
            a?.let { OrbitSlot(i, it) }
        }
    }
    val wedgeApps = remember(settings, apps) { vm.resolveSlots(SlotList.DIAL_WEDGES, settings, apps) }

    BoxWithConstraints(Modifier.fillMaxSize().background(DialTokens.bg)) {
        val w = maxWidth
        val h = maxHeight
        val density = LocalDensity.current
        val imagePx = with(density) { (w * 0.6f).roundToPx() }
        val hub = rememberDialImage(settings.dialHub, imagePx)
        val wedges = rememberWedgeImages(settings.dialWedges, settings.wedgeCount, imagePx / 2)

        HorizontalPager(
            state = pager,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = spring(0.8f, 400f)),
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            if (page == 0) DialPageOne(settings, clockAlpha = 1f - (pager.currentPageOffsetFraction.coerceAtLeast(0f) / 0.4f).coerceIn(0f, 1f))
            else DialPageTwo(settings, pageCount = pager.pageCount, current = pager.currentPage)
        }

        // Shared-element dial: lerps between page-1 and page-2 bounds with the pager offset.
        val progress = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
        val boxSize = lerp(w * 0.80f, w * 0.56f, progress)
        val centerY = lerp(h * 0.55f, h * 0.585f, progress)
        RadialDial(
            unitW = w,
            boxSize = boxSize,
            geometryScale = 1f - progress * (1f - 0.55f / 0.56f),
            orbitAlpha = 1f - progress,
            rotation = rotation,
            wedgeCount = settings.wedgeCount,
            hubImage = hub,
            wedgeImages = wedges,
            orbit = orbit,
            onHubTap = { vm.searchOpen = true },
            onHubLongPress = { pick(ImageTarget.DialHub) },
            onWedgeTap = { i -> wedgeApps.getOrNull(i)?.let { vm.launch(it, null, null) } ?: run { wedgeMenu = i } },
            onWedgeLongPress = { i -> wedgeMenu = i },
            onOrbitLongPress = { slot -> vm.editSlot = SlotTarget(SlotList.DIAL_ORBIT, slot) },
            modifier = Modifier.offset(x = (w - boxSize) / 2, y = centerY - boxSize / 2),
        )
    }

    wedgeMenu?.let { index ->
        WedgeMenuSheet(
            index = index,
            assigned = wedgeApps.getOrNull(index),
            hasImage = settings.dialWedges.getOrNull(index).orEmpty().isNotBlank(),
            onPickImage = { wedgeMenu = null; pick(ImageTarget.DialWedge(index)) },
            onClearImage = { wedgeMenu = null; vm.clearImage(ImageTarget.DialWedge(index)) },
            onAssignApp = { wedgeMenu = null; vm.editSlot = SlotTarget(SlotList.DIAL_WEDGES, index) },
            onDismiss = { wedgeMenu = null },
        )
    }
}

@Composable
private fun rememberDialImage(path: String, px: Int): ImageBitmap? {
    val vm = LocalLauncher.current
    val img by produceState(vm.images.cached(path, px, ImageTone.DUOTONE), path, px) {
        value = if (path.isBlank()) null else vm.images.load(path, px, ImageTone.DUOTONE)
    }
    return img
}

@Composable
private fun rememberWedgeImages(paths: List<String>, count: Int, px: Int): List<ImageBitmap?> {
    val vm = LocalLauncher.current
    val list by produceState(List<ImageBitmap?>(count) { null }, paths, count, px) {
        value = List(count) { i ->
            val p = paths.getOrNull(i).orEmpty()
            if (p.isBlank()) null else vm.images.load(p, px, ImageTone.DUOTONE)
        }
    }
    return list
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialPageOne(settings: LauncherSettings, clockAlpha: Float) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val use24 = settings.uses24h(true)
    val hour = if (use24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 70.dp).alpha(clockAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val clockStyle = TextStyle(fontFamily = Fonts.BigShoulders, fontWeight = FontWeight.Bold, fontSize = 54.sp, color = DialTokens.peach)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("%02d".format(hour), style = clockStyle)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(3.dp, 14.dp).rotate(12f).clip(RoundedCornerShape(2.dp)).background(DialTokens.peach))
                Spacer(Modifier.width(10.dp))
                Text("%02d".format(now.minute), style = clockStyle)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "%02d/%02d ".format(now.dayOfMonth, now.monthValue),
                    style = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = DialTokens.peach),
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    now.weekdayShort(),
                    style = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DialTokens.peach),
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 40.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(DialTokens.peachDim.copy(alpha = 0.85f))
                .combinedClickable(onClick = { vm.drawerOpen = true }, onLongClick = { vm.settingsOpen = true }),
        )
    }
}

@Composable
private fun DialPageTwo(settings: LauncherSettings, pageCount: Int, current: Int) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    val favourites = remember(settings, apps) {
        val resolved = vm.resolveSlots(SlotList.DIAL_FAVOURITES, settings, apps)
        val used = resolved.filterNotNull().map { it.key }.toSet()
        val spare = apps.filter { it.key !in used }.iterator()
        resolved.mapIndexed { i, app -> i to (app ?: if (spare.hasNext()) spare.next() else null) }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cell = (maxWidth - 40.dp) / 5
        val searchWidth = maxWidth - 72.dp
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 24.dp, start = 20.dp, end = 20.dp)) {
            favourites.chunked(5).take(4).forEach { row ->
                Row {
                    row.forEach { (slot, app) ->
                        Box(Modifier.width(cell).height(62.dp), contentAlignment = Alignment.TopCenter) {
                            if (app != null) FavouriteIcon(app, cell) { vm.editSlot = SlotTarget(SlotList.DIAL_FAVOURITES, slot) }
                        }
                    }
                }
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageDots(pageCount, current)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .width(searchWidth)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(DialTokens.searchBg)
                    .clickable { vm.searchOpen = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = DialTokens.peachDeep, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Search",
                    style = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = DialTokens.peachDeep.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.MoreVert, "Launcher settings", tint = DialTokens.peachDeep,
                    modifier = Modifier.size(18.dp).clip(CircleShape).clickable { vm.settingsOpen = true },
                )
            }
        }
    }
}

@Composable
private fun FavouriteIcon(app: AppEntry, cell: Dp, onLongClick: () -> Unit) {
    AppIconButton(
        app, glyphSize = 19.dp, tint = DialTokens.peachDeep,
        disc = DialTokens.peach, discSize = 34.dp,
        label = app.label,
        labelStyle = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 8.sp, color = DialTokens.peach.copy(alpha = 0.85f)),
        labelWidth = cell - 6.dp,
        onLongClick = onLongClick,
    )
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(width = if (i == current) 12.dp else 4.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(DialTokens.peach.copy(alpha = if (i == current) 1f else 0.5f)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WedgeMenuSheet(
    index: Int,
    assigned: AppEntry?,
    hasImage: Boolean,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onAssignApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = DialTokens.toneDark, contentColor = DialTokens.peach) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            val body = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = DialTokens.peach)
            Text("Wedge ${index + 1}", style = body.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(8.dp))
            MenuRow(Icons.Outlined.Image, if (hasImage) "Change image" else "Choose image", body, onPickImage)
            if (hasImage) MenuRow(Icons.Outlined.ImageNotSupported, "Remove image", body, onClearImage)
            MenuRow(Icons.Outlined.Apps, if (assigned != null) "Tap opens ${assigned.label} · change" else "Open an app on tap", body, onAssignApp)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, style: TextStyle, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = DialTokens.peach, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = style)
    }
}

@Composable
fun DialDrawer(onClose: () -> Unit) {
    AllAppsGridDrawer(
        GridDrawerStyle(
            background = DialTokens.bg,
            ink = DialTokens.peach,
            columns = 5,
            glyphSize = 19.dp,
            labelSize = 8.sp,
            labelFont = Fonts.SairaCondensed,
            disc = DialTokens.peach,
            discSize = 34.dp,
            glyphTint = DialTokens.peachDeep,
            rowHeight = 68.dp,
        ),
        onClose,
    )
}
