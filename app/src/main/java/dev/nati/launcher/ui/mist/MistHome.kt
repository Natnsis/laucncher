package dev.nati.launcher.ui.mist

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.ImageTone
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.data.SlotList
import dev.nati.launcher.system.SystemActions
import dev.nati.launcher.ui.SlotTarget
import dev.nati.launcher.ui.components.AllAppsGridDrawer
import dev.nati.launcher.ui.components.AppIconButton
import dev.nati.launcher.ui.components.EmptySlot
import dev.nati.launcher.ui.components.GridDrawerStyle
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.LocalReduceMotion
import dev.nati.launcher.ui.components.MistPlaceholder
import dev.nati.launcher.ui.components.MusicButtonStyle
import dev.nati.launcher.ui.components.MusicCircleButton
import dev.nati.launcher.ui.components.ParticleLayer
import dev.nati.launcher.ui.components.ScriptText
import dev.nati.launcher.ui.components.SearchPill
import dev.nati.launcher.ui.components.UserImageBackground
import dev.nati.launcher.ui.components.WeatherGlyph
import dev.nati.launcher.ui.components.ZigZagWave
import dev.nati.launcher.ui.components.amPm
import dev.nati.launcher.ui.components.clock
import dev.nati.launcher.ui.components.formatTemp
import dev.nati.launcher.ui.components.formatTempShort
import dev.nati.launcher.ui.components.greetingFor
import dev.nati.launcher.ui.components.monthName
import dev.nati.launcher.ui.components.monthShort
import dev.nati.launcher.ui.components.season
import dev.nati.launcher.ui.components.weekdayName
import dev.nati.launcher.ui.monolith.TrackText
import dev.nati.launcher.ui.theme.Fonts
import dev.nati.launcher.ui.theme.MistTokens
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

private val PageSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 400f)
private fun poppins(size: Float, color: Color = MistTokens.ink, weight: FontWeight = FontWeight.Normal, spacing: Float = 0f, lineHeight: Float = 0f) =
    TextStyle(
        fontFamily = Fonts.Poppins, fontSize = size.sp, color = color, fontWeight = weight, letterSpacing = spacing.sp,
        lineHeight = if (lineHeight > 0f) lineHeight.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
    )

@Composable
fun MistHome(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val context = LocalContext.current
    val topPager = rememberPagerState { 2 }
    val infoPager = rememberPagerState { 3 }
    LaunchedEffect(vm.homeResets) {
        if (vm.homeResets > 0) {
            topPager.animateScrollToPage(0)
            infoPager.animateScrollToPage(0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (!settings.useSystemWallpaper) {
            UserImageBackground(settings.mistImage, ImageTone.ORIGINAL) { MistPlaceholder() }
            // The forest's sky is pale; darken the top so the white music widget reads as in the video.
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.45f), 0.35f to Color.Transparent)))
        }
        ParticleLayer(running = vm.visible && !LocalReduceMotion.current)

        // Top widget pager: music / weather-greeting, with two dots at the block's bottom-right.
        Column(Modifier.statusBarsPadding().padding(top = 24.dp).fillMaxWidth()) {
            HorizontalPager(
                state = topPager,
                flingBehavior = PagerDefaults.flingBehavior(topPager, snapAnimationSpec = PageSpring),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth().height(150.dp),
            ) { page ->
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                    if (page == 0) MistMusicPage() else WeatherPage(settings)
                }
            }
            Dots(topPager, Modifier.align(Alignment.End).padding(end = 24.dp))
        }

        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = infoPager,
                flingBehavior = PagerDefaults.flingBehavior(infoPager, snapAnimationSpec = PageSpring),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth().height(210.dp),
            ) { page ->
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.BottomStart) {
                    when (page) {
                        0 -> HaveAGoodPage(settings, revealKey = infoPager.settledPage == 0)
                        1 -> SeasonPage(settings, revealKey = infoPager.settledPage == 1)
                        else -> NextEventPage()
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Dots(infoPager)
            Spacer(Modifier.height(20.dp))
            MistDock(settings, Modifier.padding(horizontal = 24.dp))
            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(58.dp)) {
                SearchPill(onOpenSearch = { vm.searchOpen = true }, onArrow = { SystemActions.webSearch(context, "") })
            }
        }
    }
}

@Composable
private fun Dots(state: PagerState, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(state.pageCount) { i ->
            Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White.copy(alpha = if (state.currentPage == i) 1f else 0.4f)))
        }
    }
}

@Composable
private fun MistMusicPage() {
    val vm = LocalLauncher.current
    val media by vm.media.collectAsState()
    val context = LocalContext.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicCircleButton(
                playing = media.isPlaying,
                style = MusicButtonStyle.GLASS,
                onClick = { if (media.hasAccess) vm.playPause() else SystemActions.openNotificationAccess(context) },
                onLongClick = { vm.openPlayer() },
            )
            Spacer(Modifier.width(14.dp))
            // The wave is drawn at 160x56dp; v2 shows it ~1.35x larger.
            Box(Modifier.size(216.dp, 76.dp)) {
                ZigZagWave(
                    Color.White, playing = media.isPlaying, strokeWidth = 1.5.dp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = 1.35f
                        scaleY = 1.35f
                        transformOrigin = TransformOrigin(0f, 0f)
                    },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        TrackText(media, Color.White, Color.White.copy(alpha = 0.6f))
    }
}

@Composable
private fun WeatherPage(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val weather by vm.weather.collectAsState()
    val battery by vm.battery.collectAsState()
    Column {
        Text("Good ${greetingFor(now.hour).lowercase()} ;", style = poppins(11f, Color.White.copy(alpha = 0.7f)))
        Text("${now.weekdayName()}, ${now.dayOfMonth} ${now.monthName()}", style = poppins(18f, weight = FontWeight.SemiBold))
        Spacer(Modifier.height(4.dp))
        val w = weather
        if (w != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(w.code, w.isDay)
                Spacer(Modifier.width(6.dp))
                Text(formatTempShort(w.tempC, settings.fahrenheit), style = poppins(32f, weight = FontWeight.Medium))
                Spacer(Modifier.width(8.dp))
                Text(
                    "${w.condition} today, wind ${Math.round(w.windKmh)} km/h, humidity ${w.humidity}%",
                    style = poppins(10f, Color.White.copy(alpha = 0.7f)),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text("Weather unavailable · set a city in settings", style = poppins(10f, Color.White.copy(alpha = 0.7f)))
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp, 11.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(battery.level / 100f).clip(CircleShape).background(Color.White))
            }
            Spacer(Modifier.width(6.dp))
            Text("Battery left ${battery.level}%", style = poppins(10f))
        }
    }
}

@Composable
private fun HaveAGoodPage(settings: LauncherSettings, revealKey: Boolean) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val weather by vm.weather.collectAsState()
    val use24 = settings.uses24h(false)
    Column {
        Text("${now.monthShort().uppercase()}.${now.dayOfMonth}", style = poppins(10f, weight = FontWeight.Bold, spacing = 2f))
        Spacer(Modifier.height(6.dp))
        Box {
            Text(
                "Have a good",
                style = TextStyle(fontFamily = Fonts.Montserrat, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, color = Color.White),
            )
            ScriptText(
                now.weekdayName(), MistTokens.accentRed, 40.sp, revealKey = revealKey,
                modifier = Modifier.offset(x = (-5).dp, y = 14.dp).rotate(-4f),
            )
        }
        Spacer(Modifier.height(4.dp))
        val w = weather
        val para = if (w != null) {
            "Today's ${w.condition} & current temperature ${formatTemp(w.tempC, settings.fahrenheit)} outside. " +
                "Wind speed ${Math.round(w.windKmh)} km/h, current humidity is ${w.humidity}%."
        } else {
            "Weather is unavailable right now. Allow location or set a city in launcher settings."
        }
        Text(para, style = poppins(10f, MistTokens.inkSoft.copy(alpha = 0.85f), lineHeight = 14f), maxLines = 3, modifier = Modifier.fillMaxWidth(0.85f))
        Spacer(Modifier.height(6.dp))
        Text(
            if (use24) now.clock(true) else "${now.clock(false)} | ${now.amPm()}",
            style = poppins(10f, weight = FontWeight.Bold),
        )
    }
}

@Composable
private fun SeasonPage(settings: LauncherSettings, revealKey: Boolean) {
    val vm = LocalLauncher.current
    val context = LocalContext.current
    val now by vm.now.collectAsState()
    val weather by vm.weather.collectAsState()
    val apps by vm.apps.collectAsState()
    // Uninstalled shortcut apps are replaced by the last apps in the list (the docks take the first ones).
    val shortcuts = remember(settings, apps) {
        val resolved = vm.resolveSlots(SlotList.MIST_SHORTCUTS, settings, apps)
        val used = resolved.filterNotNull().map { it.key }.toSet()
        val spare = apps.filter { it.key !in used }.asReversed().iterator()
        resolved.map { it ?: if (spare.hasNext()) spare.next() else null }
    }
    Column {
        Text("It's", style = poppins(10f))
        Box {
            ScriptText(season(now, settings.southernHemisphere), Color.White, 46.sp, revealKey = revealKey, family = Fonts.Allison)
            Canvas(Modifier.matchParentSize()) {
                // Underline flourish: a long shallow swash under the word.
                val p = Path().apply {
                    moveTo(size.width * 0.05f, size.height * 0.86f)
                    cubicTo(size.width * 0.4f, size.height * 0.8f, size.width * 0.8f, size.height * 0.95f, size.width * 1.1f, size.height * 0.78f)
                }
                drawPath(p, Color.White.copy(alpha = 0.85f), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        val place = weather?.let { w -> listOf(w.city, w.condition).filter { it.isNotBlank() }.joinToString(", ") }
        Text(
            "${now.weekdayName()}, ${now.dayOfMonth} ${now.monthShort()}" + (place?.let { " | $it" } ?: ""),
            style = poppins(10f),
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            shortcuts.forEachIndexed { i, app ->
                if (app != null) {
                    AppIconButton(
                        app, glyphSize = 22.dp, tint = Color(0xFF444444).copy(alpha = 0.85f),
                        disc = Color.White, discSize = 40.dp,
                        onLongClick = { vm.editSlot = SlotTarget(SlotList.MIST_SHORTCUTS, i) },
                    )
                } else {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f))) {
                        EmptySlot(40.dp, Color.Black, onAssign = { vm.editSlot = SlotTarget(SlotList.MIST_SHORTCUTS, i) })
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            Box(
                Modifier.size(84.dp, 34.dp).clip(CircleShape).background(MistTokens.accentOrange).clickable { SystemActions.openClock(context) },
                contentAlignment = Alignment.Center,
            ) {
                Text(now.clock(settings.uses24h(false)), style = poppins(12f, weight = FontWeight.Medium))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.clickable { SystemActions.openAssistant(context) }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text("Google Now", style = poppins(10f))
        }
    }
}

@Composable
private fun NextEventPage() {
    val vm = LocalLauncher.current
    val context = LocalContext.current
    val now by vm.now.collectAsState()
    val event by vm.nextEvent.collectAsState()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshCalendar() }
    Column(Modifier.clickable { SystemActions.openCalendar(context) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(MistTokens.calendarYellow), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CalendarMonth, null, tint = Color(0xFF3A2E00), modifier = Modifier.size(10.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(
                "${now.clock(false)}${now.amPm()} ${now.weekdayName().uppercase()}",
                style = poppins(8f, weight = FontWeight.Bold, spacing = 1f),
            )
        }
        Spacer(Modifier.height(6.dp))
        val e = event
        when {
            e != null -> {
                val start = LocalDateTime.ofInstant(Instant.ofEpochMilli(e.begin), ZoneId.systemDefault())
                Text(e.title.ifEmpty { "Untitled event" }, style = poppins(14f, weight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (e.allDay) "All day · ${start.weekdayName()}" else "${start.weekdayName()} · ${start.clock(false)} ${start.amPm()}",
                    style = poppins(8f, Color.White.copy(alpha = 0.7f)),
                )
            }
            !vm.calendarPermitted() -> {
                Text("Next event", style = poppins(18f, weight = FontWeight.SemiBold))
                Text(
                    "Tap here to allow calendar access",
                    style = poppins(8f, Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier.clickable { ask.launch(Manifest.permission.READ_CALENDAR) },
                )
            }
            else -> {
                Text("No upcoming events", style = poppins(18f, weight = FontWeight.SemiBold))
                Text("Nothing in the next 7 days", style = poppins(8f, Color.White.copy(alpha = 0.7f)))
            }
        }
    }
}

@Composable
private fun MistDock(settings: LauncherSettings, modifier: Modifier) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    // Empty / uninstalled slots borrow other apps so the dock always shows all six, like v2.
    val slots = remember(settings, apps) {
        val resolved = vm.resolveSlots(SlotList.MIST_DOCK, settings, apps)
        val used = resolved.filterNotNull().map { it.key }.toSet()
        val spare = apps.filter { it.key !in used }.iterator()
        resolved.map { it ?: if (spare.hasNext()) spare.next() else null }
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        slots.forEachIndexed { i, app ->
            if (app != null) {
                AppIconButton(app, glyphSize = 41.dp, tint = Color.White, onLongClick = { vm.editSlot = SlotTarget(SlotList.MIST_DOCK, i) })
            }
        }
    }
}

@Composable
fun MistDrawer(onClose: () -> Unit) {
    AllAppsGridDrawer(
        GridDrawerStyle(
            background = MistTokens.drawerBg.copy(alpha = 0.97f),
            ink = Color.White,
            columns = 4,
            glyphSize = 47.dp,
            labelSize = 11.sp,
            rowHeight = 106.dp,
            labelFont = Fonts.Poppins,
            particles = true,
        ),
        onClose,
    )
}
