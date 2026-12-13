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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.layout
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
import dev.nati.launcher.ui.components.ClockFace
import dev.nati.launcher.data.ClockStyle
import dev.nati.launcher.data.SlotList
import dev.nati.launcher.ui.components.UserImageBackground
import dev.nati.launcher.ui.ImageTarget
import dev.nati.launcher.ui.SlotTarget
import dev.nati.launcher.ui.components.AllAppsGridDrawer
import dev.nati.launcher.ui.components.AppIconButton
import dev.nati.launcher.ui.components.GridDrawerStyle
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.weekdayShort
import dev.nati.launcher.ui.theme.DialTokens
import dev.nati.launcher.ui.theme.Fonts

/** Vertical positions as fractions of screen height, measured from the v3 video. */
private const val CLOCK_CENTER = 0.23f
private const val DATE_CENTER = 0.322f
private const val DIAL_CENTER_P1 = 0.57f
private const val DIAL_CENTER_P2 = 0.665f
private const val BUTTON_CENTER = 0.86f
/** Centre of clock + date for the non-Dial faces, clear of the wheel. */
private const val FACE_CENTER = 0.2f
private const val GRID_TOP = 0.07f
private const val PILL_CENTER = 0.9f

/** Places the element so its vertical centre sits at [y] from the top of the parent. */
fun Modifier.centerAtY(y: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minHeight = 0))
    layout(p.width, p.height) { p.place(0, y.roundToPx() - p.height / 2) }
}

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
            vm.orbitExpanded = true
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
        DialWallpaper(settings.wallpaper)
        val w = maxWidth
        val h = maxHeight
        val hub = rememberHubImage(settings)
        val wedges = rememberWedgeImages(settings)

        HorizontalPager(
            state = pager,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = spring(0.8f, 400f)),
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            if (page == 0) DialPageOne(settings, h, clockAlpha = 1f - (pager.currentPageOffsetFraction.coerceAtLeast(0f) / 0.4f).coerceIn(0f, 1f))
            else DialPageTwo(settings, w, h, pageCount = pager.pageCount, current = pager.currentPage)
        }

        // Shared-element dial: keeps its size and slides between the page-1 and page-2 positions.
        val progress = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
        val centerY = lerp(h * DIAL_CENTER_P1, h * DIAL_CENTER_P2, progress)
        val box = w * DIAL_BOX
        RadialDial(
            unitW = w,
            orbitAlpha = 1f - progress,
            rotation = rotation,
            orbitExpanded = vm.orbitExpanded,
            onOrbitExpandedChange = { vm.orbitExpanded = it },
            wedgeCount = settings.wedgeCount,
            hub = hub,
            wedges = wedges,
            orbit = orbit,
            onHubLongPress = { vm.searchOpen = true },
            onWedgeTap = { i -> wedgeApps.getOrNull(i)?.let { vm.launch(it, null, null) } ?: run { wedgeMenu = i } },
            onWedgeLongPress = { i -> wedgeMenu = i },
            onOrbitLongPress = { slot -> vm.editSlot = SlotTarget(SlotList.DIAL_ORBIT, slot) },
            onTouchDown = { vm.wheelTouched = it },
            modifier = Modifier.offset(x = (w - box) / 2, y = centerY - box / 2),
        )
    }

    wedgeMenu?.let { index ->
        WedgeMenuSheet(
            index = index,
            assigned = wedgeApps.getOrNull(index),
            hasImage = settings.dialWedges.getOrNull(index).orEmpty().isNotBlank(),
            onPickImage = { wedgeMenu = null; pick(ImageTarget.DialWedge(index)) },
            onClearImage = { wedgeMenu = null; vm.clearImage(ImageTarget.DialWedge(index)) },
            onPickHub = { wedgeMenu = null; pick(ImageTarget.DialHub) },
            onAssignApp = { wedgeMenu = null; vm.editSlot = SlotTarget(SlotList.DIAL_WEDGES, index) },
            onDismiss = { wedgeMenu = null },
        )
    }
}

/** Solid palette colour, or the chosen wallpaper under a scrim so the clock and wheel stay readable. */
@Composable
fun DialWallpaper(wallpaper: String) {
    when (wallpaper) {
        "" -> Box(Modifier.fillMaxSize().background(DialTokens.bg))
        else -> {
            UserImageBackground(wallpaper, ImageTone.ORIGINAL) { Box(Modifier.fillMaxSize().background(DialTokens.bg)) }
            // Theme-tinted scrim, a little heavier behind the clock at the top.
            val scrim = DialTokens.palette.scrim.takeIf { it > 0f } ?: 0.45f
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to DialTokens.bg.copy(alpha = (scrim + 0.2f).coerceAtMost(0.9f)),
                        0.35f to DialTokens.bg.copy(alpha = scrim),
                        1f to DialTokens.bg.copy(alpha = scrim),
                    ),
                ),
            )
        }
    }
}

private const val DIAL_IMAGE_PX = 640

/** Hub: the user's image, or the forest zoomed onto its lookout tower. */
@Composable
fun rememberHubImage(settings: LauncherSettings): DialImage {
    val vm = LocalLauncher.current
    val path = settings.hubImage
    val img by produceState(vm.images.cached(path, DIAL_IMAGE_PX, ImageTone.ORIGINAL), path) {
        value = vm.images.load(path, DIAL_IMAGE_PX, ImageTone.ORIGINAL)
    }
    return if (settings.dialHub.isBlank()) DialImage(img, zoom = 0.55f, fx = 0.47f, fy = 0.2f) else DialImage(img)
}

/** Wedges: the user's images, or the two bundled images with each wedge zoomed onto a different region. */
@Composable
fun rememberWedgeImages(settings: LauncherSettings): List<DialImage> {
    val vm = LocalLauncher.current
    val count = settings.wedgeCount
    val paths = List(count) { settings.wedgeImage(it) }
    val bitmaps by produceState(List<ImageBitmap?>(count) { null }, paths) {
        value = paths.map { vm.images.load(it, DIAL_IMAGE_PX, ImageTone.ORIGINAL) }
    }
    return List(count) { i ->
        val custom = settings.dialWedges.getOrNull(i).orEmpty().isNotBlank()
        if (custom) DialImage(bitmaps.getOrNull(i))
        else DialImage(bitmaps.getOrNull(i), zoom = 0.42f, fx = (0.15f + i * 0.37f) % 1f, fy = 0.3f + (i * 0.23f) % 0.45f)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialPageOne(settings: LauncherSettings, h: Dp, clockAlpha: Float) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val use24 = settings.uses24h(true)
    val hour = if (use24) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
    Box(Modifier.fillMaxSize()) {
        val dateRow: @Composable (Modifier) -> Unit = { m ->
            Row(m, verticalAlignment = Alignment.Bottom) {
                Text(
                    "%02d/%02d ".format(now.dayOfMonth, now.monthValue),
                    style = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = DialTokens.peach),
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    now.weekdayShort(),
                    style = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = DialTokens.peach),
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        if (settings.clockStyle == ClockStyle.DIAL) {
            // The video's layout: clock and date each pinned to their own height.
            ClockFace(ClockStyle.DIAL, hour, now.minute, DialTokens.peach, modifier = Modifier.align(Alignment.TopCenter).centerAtY(h * CLOCK_CENTER).alpha(clockAlpha))
            dateRow(Modifier.align(Alignment.TopCenter).centerAtY(h * DATE_CENTER).alpha(clockAlpha))
        } else {
            // Other faces differ in height, so the date follows the clock and the pair is centred above the wheel.
            Column(
                Modifier.align(Alignment.TopCenter).centerAtY(h * FACE_CENTER).alpha(clockAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ClockFace(settings.clockStyle, hour, now.minute, DialTokens.peach, accent = DialTokens.peachDim)
                dateRow(Modifier)
            }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .centerAtY(h * BUTTON_CENTER)
                .size(44.dp)
                .clip(CircleShape)
                .background(DialTokens.peachDim.copy(alpha = 0.85f))
                .combinedClickable(onClick = { vm.drawerOpen = true }, onLongClick = { vm.settingsOpen = true }),
        )
    }
}

@Composable
private fun DialPageTwo(settings: LauncherSettings, w: Dp, h: Dp, pageCount: Int, current: Int) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    val favourites = remember(settings, apps) {
        val resolved = vm.resolveSlots(SlotList.DIAL_FAVOURITES, settings, apps)
        val used = resolved.filterNotNull().map { it.key }.toSet()
        val spare = apps.filter { it.key !in used }.iterator()
        resolved.mapIndexed { i, app -> i to (app ?: if (spare.hasNext()) spare.next() else null) }
    }
    Box(Modifier.fillMaxSize()) {
        val cell = (w - 28.dp) / 4
        Column(Modifier.fillMaxWidth().padding(top = h * GRID_TOP, start = 14.dp, end = 14.dp)) {
            favourites.chunked(4).take(4).forEach { row ->
                Row {
                    row.forEach { (slot, app) ->
                        Box(Modifier.width(cell).height(w * 0.245f), contentAlignment = Alignment.TopCenter) {
                            if (app != null) FavouriteIcon(app, cell) { vm.editSlot = SlotTarget(SlotList.DIAL_FAVOURITES, slot) }
                        }
                    }
                }
            }
        }
        // Short pill, left of centre, with the page dots above it (as in the video).
        val pillW = w * 0.58f
        val pillH = 54.dp
        Column(
            Modifier.offset(x = w * 0.1f, y = h * PILL_CENTER - pillH / 2 - 20.dp).width(pillW),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageDots(pageCount, current)
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(pillH)
                    .clip(CircleShape)
                    .background(DialTokens.searchBg)
                    .clickable { vm.searchOpen = true }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = DialTokens.peachDeep.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Search",
                    style = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = DialTokens.peachDeep.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.MoreVert, "Launcher settings", tint = DialTokens.peachDeep.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp).clip(CircleShape).clickable { vm.settingsOpen = true },
                )
            }
        }
    }
}

@Composable
private fun FavouriteIcon(app: AppEntry, cell: Dp, onLongClick: () -> Unit) {
    AppIconButton(
        app, glyphSize = 36.dp, tint = DialTokens.peach,
        disc = DialTokens.iconDisc, discSize = 64.dp,
        label = app.label,
        labelStyle = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = DialTokens.peach.copy(alpha = 0.85f)),
        labelWidth = cell - 6.dp,
        onLongClick = onLongClick,
    )
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(width = if (i == current) 14.dp else 5.dp, height = 5.dp)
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
    onPickHub: () -> Unit,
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
            MenuRow(Icons.Outlined.Image, "Change centre image", body, onPickHub)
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
            columns = 4,
            glyphSize = 36.dp,
            labelSize = 14.sp,
            labelFont = Fonts.SairaCondensed,
            disc = DialTokens.iconDisc,
            discSize = 64.dp,
            glyphTint = DialTokens.peach,
            rowHeight = 106.dp,
        ),
        onClose,
    )
}
