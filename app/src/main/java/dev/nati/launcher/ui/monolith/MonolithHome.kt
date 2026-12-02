package dev.nati.launcher.ui.monolith

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.BatteryState
import dev.nati.launcher.data.ImageTone
import dev.nati.launcher.data.LauncherSettings
import dev.nati.launcher.data.MediaState
import dev.nati.launcher.data.SlotList
import dev.nati.launcher.system.SystemActions
import dev.nati.launcher.ui.SlotTarget
import dev.nati.launcher.ui.components.AppIconButton
import dev.nati.launcher.ui.components.LocalLauncher
import dev.nati.launcher.ui.components.LocalReduceMotion
import dev.nati.launcher.ui.components.MonolithPlaceholder
import dev.nati.launcher.ui.components.MusicButtonStyle
import dev.nati.launcher.ui.components.MusicCircleButton
import dev.nati.launcher.ui.components.SearchPill
import dev.nati.launcher.ui.components.UserImageBackground
import dev.nati.launcher.ui.components.ZigZagWave
import dev.nati.launcher.ui.components.clock
import dev.nati.launcher.ui.components.formatTemp
import dev.nati.launcher.ui.components.greetingFor
import dev.nati.launcher.ui.components.monthName
import dev.nati.launcher.ui.components.ordinal
import dev.nati.launcher.ui.components.weekdayName
import dev.nati.launcher.ui.theme.Fonts
import dev.nati.launcher.ui.theme.MonolithTokens

private val PageSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 400f)

@Composable
fun MonolithHome(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val topPager = rememberPagerState { 2 }
    val pillPager = rememberPagerState { 3 }

    LaunchedEffect(vm.homeResets) {
        if (vm.homeResets > 0) {
            topPager.animateScrollToPage(0)
            pillPager.animateScrollToPage(0)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = maxHeight
        if (!settings.useSystemWallpaper) {
            UserImageBackground(settings.monolithImage, ImageTone.ORIGINAL) { MonolithPlaceholder() }
        }

        // Top block: 2-page pager (welcome / music) over the light sky, no dots.
        HorizontalPager(
            state = topPager,
            flingBehavior = PagerDefaults.flingBehavior(topPager, snapAnimationSpec = PageSpring),
            modifier = Modifier.statusBarsPadding().padding(top = 28.dp).fillMaxWidth().height(screenH * 0.3f),
            verticalAlignment = Alignment.Top,
        ) { page ->
            Box(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                if (page == 0) WelcomeBlock(settings) else MusicBlock()
            }
        }

        GreetingBlock(
            settings,
            Modifier.align(Alignment.TopEnd).padding(top = screenH * 0.565f, end = 24.dp),
        )

        // Bottom: dock row, pager indicator, 3-page pill.
        val swiping = pillPager.isScrollInProgress
        val dockAlpha by animateFloatAsState(if (swiping) 0.25f else 1f, tween(200, easing = FastOutSlowInEasing), label = "dockAlpha")
        val dockShift by animateFloatAsState(if (swiping) 4f else 0f, tween(200, easing = FastOutSlowInEasing), label = "dockShift")
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Dock(
                Modifier.graphicsLayer {
                    alpha = dockAlpha
                    translationY = dockShift * density
                },
                settings,
            )
            Spacer(Modifier.height(14.dp))
            val position = pillPager.currentPage + pillPager.currentPageOffsetFraction
            val stretch = kotlin.math.abs(pillPager.currentPageOffsetFraction)
            Box(
                Modifier
                    .offset(x = ((position - 1f) * 10f).dp)
                    .size(width = (12f + stretch * 14f).dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(MonolithTokens.inkLight.copy(alpha = 0.6f)),
            )
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth().height(58.dp).clip(CircleShape)) {
                HorizontalPager(
                    state = pillPager,
                    flingBehavior = PagerDefaults.flingBehavior(pillPager, snapAnimationSpec = PageSpring),
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> {
                            val context = LocalContext.current
                            SearchPill(
                                onOpenSearch = { vm.searchOpen = true },
                                onArrow = { SystemActions.webSearch(context, "") },
                            )
                        }
                        1 -> NowPlayingCapsule()
                        else -> BatteryCapsule()
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeBlock(settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val weather by vm.weather.collectAsState()
    val battery by vm.battery.collectAsState()
    val ink = MonolithTokens.inkDark
    val info = TextStyle(fontFamily = Fonts.Poppins, fontSize = 12.sp, lineHeight = 17.sp, color = ink.copy(alpha = 0.8f))

    Column(Modifier.fillMaxWidth()) {
        BasicText(
            "WELCOME",
            style = TextStyle(fontFamily = Fonts.Montserrat, fontWeight = FontWeight.Black, fontSize = 46.sp, letterSpacing = (-0.5).sp, color = ink),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 72.sp, stepSize = 1.sp),
            modifier = Modifier.fillMaxWidth(0.86f),
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.size(7.dp).background(ink))
        Spacer(Modifier.height(8.dp))
        // Battery sits on the same bottom line as the info text, as in v1.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("It's ${now.weekdayName()}", style = info)
                weather?.let { w ->
                    Text("${w.condition} ${formatTemp(w.tempC, settings.fahrenheit)}", style = info)
                    val place = listOf(w.city, w.country).filter { it.isNotBlank() }.joinToString(", ")
                    if (place.isNotEmpty()) Text(place, style = info)
                }
            }
            BatteryReadout(battery, Modifier.padding(bottom = 3.dp))
        }
    }
}

@Composable
private fun BatteryReadout(battery: BatteryState, modifier: Modifier = Modifier) {
    Column(modifier.width(78.dp), horizontalAlignment = Alignment.End) {
        Text(
            "${battery.level}%",
            style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, color = MonolithTokens.inkDark),
        )
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(7.dp)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(battery.level / 100f).background(MonolithTokens.inkDark))
        }
    }
}

@Composable
private fun MusicBlock() {
    val vm = LocalLauncher.current
    val media by vm.media.collectAsState()
    val context = LocalContext.current
    val ink = MonolithTokens.inkDark
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicCircleButton(
                playing = media.isPlaying,
                style = MusicButtonStyle.OUTLINE_DARK,
                onClick = { if (media.hasAccess) vm.playPause() else SystemActions.openNotificationAccess(context) },
                onLongClick = { vm.openPlayer() },
            )
            Spacer(Modifier.width(12.dp))
            ZigZagWave(ink, playing = media.isPlaying && LocalReduceMotion.current.not())
        }
        Spacer(Modifier.height(8.dp))
        TrackText(media, ink, MonolithTokens.muted)
    }
}

@Composable
fun TrackText(media: MediaState, ink: Color, muted: Color) {
    val vm = LocalLauncher.current
    val context = LocalContext.current
    val title = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = ink)
    val sub = TextStyle(fontFamily = Fonts.Poppins, fontSize = 10.sp, color = muted)
    when {
        !media.hasAccess -> Column(Modifier.clickable { SystemActions.openNotificationAccess(context) }) {
            Text("Music controls are off", style = title)
            Text("Tap to allow notification access", style = sub)
        }
        media.title.isEmpty() -> Column(Modifier.alpha(0.5f)) {
            Text("Nothing playing", style = title)
            Text("Start something in your music app", style = sub)
        }
        else -> Column(Modifier.alpha(if (media.isStale) 0.5f else 1f).widthIn(max = 220.dp).clickable { vm.openPlayer() }) {
            Text(media.title, style = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(media.artist, style = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GreetingBlock(settings: LauncherSettings, modifier: Modifier) {
    val vm = LocalLauncher.current
    val now by vm.now.collectAsState()
    val ink = MonolithTokens.inkLight
    val big = TextStyle(fontFamily = Fonts.Montserrat, fontWeight = FontWeight.Black, fontSize = 37.sp, lineHeight = 40.sp, color = ink)
    Column(modifier, horizontalAlignment = Alignment.End) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text(now.weekdayName(), style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 11.sp, color = ink))
                Text(
                    "${ordinal(now.dayOfMonth)} ${now.monthName()}",
                    style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = ink),
                )
            }
            Spacer(Modifier.width(12.dp))
            // As wide as "Afternoon": "Good" on the left, the time pushed to the right end.
            Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.Start) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Good", style = big, modifier = Modifier.alignByBaseline())
                    Text(
                        now.clock(settings.uses24h(false)),
                        style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = ink),
                        modifier = Modifier.alignByBaseline(),
                    )
                }
                Text(greetingFor(now.hour), style = big)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.size(31.dp, 5.dp).background(ink))
    }
}

@Composable
private fun Dock(modifier: Modifier, settings: LauncherSettings) {
    val vm = LocalLauncher.current
    val apps by vm.apps.collectAsState()
    // Empty / uninstalled slots borrow other apps so the dock always shows all six, like v1.
    val slots = remember(settings, apps) {
        val resolved = vm.resolveSlots(SlotList.MONOLITH_DOCK, settings, apps)
        val used = resolved.filterNotNull().map { it.key }.toSet()
        val spare = apps.filter { it.key !in used }.iterator()
        resolved.map { it ?: if (spare.hasNext()) spare.next() else null }
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        slots.forEachIndexed { i, app ->
            if (app != null) {
                AppIconButton(
                    app, glyphSize = 41.dp, tint = MonolithTokens.inkLight,
                    onLongClick = { vm.editSlot = SlotTarget(SlotList.MONOLITH_DOCK, i) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingCapsule() {
    val vm = LocalLauncher.current
    val media by vm.media.collectAsState()
    val context = LocalContext.current
    val dark = Color(0xFF333333)
    Row(
        Modifier
            .fillMaxSize()
            .background(MonolithTokens.pillBg)
            .combinedClickable(
                onClick = { if (media.hasAccess) vm.playPause() else SystemActions.openNotificationAccess(context) },
                onLongClick = { vm.openPlayer() },
            )
            .padding(start = 7.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF1B1B1D)).border(2.dp, Color(0xFF1B1B1D), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val art = media.art
            if (art != null) {
                val bmp = remember(art) { art.asImageBitmap() }
                Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().padding(2.dp).clip(CircleShape))
            } else {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                media.artist.ifEmpty { if (media.hasAccess) "Nothing playing" else "Music controls are off" },
                style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF222222)),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                media.title.ifEmpty { if (media.hasAccess) "Play something" else "Tap to allow access" },
                style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 11.sp, color = MonolithTokens.muted),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = dark, modifier = Modifier.size(20.dp).clickable { vm.previousTrack() })
            Icon(
                if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (media.isPlaying) "Pause" else "Play",
                tint = dark, modifier = Modifier.size(20.dp).clickable { vm.playPause() },
            )
            Icon(Icons.Rounded.SkipNext, "Next", tint = dark, modifier = Modifier.size(20.dp).clickable { vm.nextTrack() })
        }
    }
}

@Composable
private fun BatteryCapsule() {
    val vm = LocalLauncher.current
    val battery by vm.battery.collectAsState()
    val reduceMotion = LocalReduceMotion.current
    val pulse = rememberInfiniteTransition(label = "charge")
    val pulseAlpha by pulse.animateFloat(
        1f, 0.85f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "chargeAlpha",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(MonolithTokens.pillTrack)) {
        val fillW = (maxWidth * (battery.level / 100f)).coerceAtLeast(maxHeight)
        Box(
            Modifier
                .fillMaxHeight()
                .width(fillW)
                .alpha(if (battery.charging && !reduceMotion) pulseAlpha else 1f)
                .clip(RoundedCornerShape(50))
                .background(Color.White),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                "${battery.level}%",
                style = TextStyle(fontFamily = Fonts.Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color(0xFF222222)),
                modifier = Modifier.padding(start = 18.dp),
            )
        }
        Icon(
            Icons.Rounded.Bolt,
            if (battery.charging) "Charging" else null,
            // The bolt sits under the white fill once the level is high enough to reach it.
            tint = when {
                battery.level >= 92 -> Color(0xFF222222)
                battery.charging -> Color.White
                else -> Color(0xFF8A8A8A)
            },
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 20.dp).size(16.dp),
        )
    }
}
