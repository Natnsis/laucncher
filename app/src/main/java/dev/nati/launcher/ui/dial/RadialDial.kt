package dev.nati.launcher.ui.dial

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.nati.launcher.data.AppEntry
import dev.nati.launcher.ui.components.AppIconButton
import dev.nati.launcher.ui.components.LocalReduceMotion
import dev.nati.launcher.ui.components.angleDegrees
import dev.nati.launcher.ui.components.rememberNoise
import dev.nati.launcher.ui.theme.DialTokens
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** Geometry as fractions of the screen width W, measured from the v3 reference video. */
const val HUB_R = 0.14f
const val WEDGE_OUTER_R = 0.295f
const val ORBIT_R = 0.40f
const val ARC_R = 0.49f
/** Square box the dial draws in (fraction of W): arcs plus a little margin. */
const val DIAL_BOX = 1.0f

class OrbitSlot(val slotIndex: Int, val app: AppEntry)

/** A wedge / hub image plus how much of it to show: 1 = whole image, smaller = a zoomed-in region at [fx],[fy]. */
class DialImage(val bitmap: ImageBitmap?, val zoom: Float = 1f, val fx: Float = 0.5f, val fy: Float = 0.5f)

/**
 * Hub + wedge ring + icon orbit + fixed guide arcs. Hub, wedges and orbit rotate as one disk under drag,
 * fling with exponential decay and snap an icon to 12 o'clock. Tapping the hub spins the orbit icons into
 * the wheel (and back out). [orbitAlpha] is the page-2 fade.
 */
@Composable
fun RadialDial(
    unitW: Dp,
    orbitAlpha: Float,
    rotation: Animatable<Float, AnimationVector1D>,
    orbitExpanded: Boolean,
    onOrbitExpandedChange: (Boolean) -> Unit,
    wedgeCount: Int,
    hub: DialImage,
    wedges: List<DialImage>,
    orbit: List<OrbitSlot>,
    onHubLongPress: () -> Unit,
    onWedgeTap: (Int) -> Unit,
    onWedgeLongPress: (Int) -> Unit,
    onOrbitLongPress: (Int) -> Unit,
    onTouchDown: (onWheel: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val noise = rememberNoise()
    val noiseBrush = remember(noise) { ShaderBrush(ImageShader(noise, TileMode.Repeated, TileMode.Repeated)) }

    var spinVelocity by remember { mutableFloatStateOf(0f) }
    // 1 = icons out on the orbit, 0 = retracted into the wedge ring.
    val orbitOut = remember { Animatable(if (orbitExpanded) 1f else 0f) }

    val orbitCount = orbit.size.coerceAtLeast(1)
    val step = 360f / orbitCount
    val wPx = with(density) { unitW.toPx() }
    val boxSize = unitW * DIAL_BOX
    val iconDisc = 56.dp

    val currentStep by rememberUpdatedState(step)
    val currentWedgeTap by rememberUpdatedState(onWedgeTap)
    val currentWedgeLong by rememberUpdatedState(onWedgeLongPress)
    val currentHubLong by rememberUpdatedState(onHubLongPress)
    val currentWedgeCount by rememberUpdatedState(wedgeCount)
    val currentExpanded by rememberUpdatedState(orbitExpanded)
    val currentExpandedChange by rememberUpdatedState(onOrbitExpandedChange)
    val currentTouchDown by rememberUpdatedState(onTouchDown)

    suspend fun snapToSlot() {
        val s = currentStep
        rotation.animateTo((rotation.value / s).roundToInt() * s, if (reduceMotion) spring(1f, 10_000f) else spring(0.7f, 300f)) {
            spinVelocity = velocity
        }
        spinVelocity = 0f
    }

    // Hub tap: a fast spin while the icons slide in to (or out from) the wheel's edge.
    LaunchedEffect(orbitExpanded) {
        if ((orbitOut.value == 1f) == orbitExpanded) return@LaunchedEffect
        if (reduceMotion) { orbitOut.snapTo(if (orbitExpanded) 1f else 0f); return@LaunchedEffect }
        launch {
            rotation.animateTo(rotation.value + 540f, tween(950, easing = FastOutSlowInEasing)) { spinVelocity = velocity }
            snapToSlot()
        }
        orbitOut.animateTo(if (orbitExpanded) 1f else 0f, tween(if (orbitExpanded) 700 else 800, delayMillis = if (orbitExpanded) 0 else 150, easing = FastOutSlowInEasing))
    }

    // Haptic tick each time an orbit slot passes 12 o'clock.
    LaunchedEffect(step) {
        var last = Int.MIN_VALUE
        snapshotFlow { floor((rotation.value + step / 2f) / step).toInt() }.collect { idx ->
            if (last != Int.MIN_VALUE && idx != last && orbitOut.value > 0.5f && orbitAlpha > 0.5f) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            last = idx
        }
    }

    // Unit wedge paths around (0,0), rotated at draw time so nothing allocates per frame.
    val wedgePaths = remember(wPx, wedgeCount) {
        val inner = HUB_R * wPx
        val outer = WEDGE_OUTER_R * wPx
        val sweep = 360f / wedgeCount
        List(wedgeCount) { i ->
            val start = -90f + i * sweep
            Path().apply {
                arcTo(Rect(Offset.Zero, outer), start, sweep, forceMoveTo = true)
                arcTo(Rect(Offset.Zero, inner), start + sweep, -sweep, forceMoveTo = false)
                close()
            }
        }
    }
    val hubPath = remember(wPx) { Path().apply { addOval(Rect(Offset.Zero, HUB_R * wPx)) } }

    // Read only inside draw / layer blocks, so a spin redraws the wheel without recomposing it.
    fun speed() = abs(spinVelocity)
    fun blurring() = speed() > 250f && !reduceMotion

    fun orbitRadius() = WEDGE_OUTER_R * wPx * 0.92f + (ORBIT_R - WEDGE_OUTER_R * 0.92f) * wPx * orbitOut.value

    Box(
        modifier
            .size(boxSize)
            .pointerInput(wPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    // Only the wheel and its orbit spin; swipes outside it page the home screen.
                    val onWheel = (down.position - center).getDistance() <= ORBIT_R * wPx + 22.dp.toPx()
                    currentTouchDown(onWheel)
                    if (!onWheel) return@awaitEachGesture
                    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        ?: return@awaitEachGesture
                    // Spinning a retracted wheel brings the icons back out, as in the video.
                    if (!currentExpanded) currentExpandedChange(true)
                    scope.launch { rotation.stop() }
                    val tracker = VelocityTracker1D(isDataDifferential = false)
                    var lastAngle = (start.position - center).angleDegrees()
                    var accum = rotation.value
                    tracker.addDataPoint(start.uptimeMillis, accum)
                    drag(start.id) { change ->
                        val a = (change.position - center).angleDegrees()
                        var delta = a - lastAngle
                        if (delta > 180f) delta -= 360f else if (delta < -180f) delta += 360f
                        lastAngle = a
                        accum += delta
                        tracker.addDataPoint(change.uptimeMillis, accum)
                        spinVelocity = tracker.calculateVelocity()
                        scope.launch { rotation.snapTo(accum) }
                        change.consume()
                    }
                    val velocity = (tracker.calculateVelocity() * 1.4f).coerceIn(-6000f, 6000f)
                    scope.launch {
                        if (!reduceMotion && abs(velocity) > 40f) {
                            rotation.animateDecay(velocity, exponentialDecay(frictionMultiplier = 0.28f)) { spinVelocity = this.velocity }
                        }
                        snapToSlot()
                    }
                }
            },
    ) {
        Canvas(
            Modifier
                .size(boxSize)
                .pointerInput(wPx) {
                    fun hit(pos: Offset): Int? {
                        val v = pos - Offset(size.width / 2f, size.height / 2f)
                        val r = v.getDistance()
                        if (r <= HUB_R * wPx) return -1
                        if (r > WEDGE_OUTER_R * wPx) return null
                        var local = (v.angleDegrees() + 90f - rotation.value) % 360f
                        if (local < 0f) local += 360f
                        return (local / (360f / currentWedgeCount)).toInt().coerceIn(0, currentWedgeCount - 1)
                    }
                    detectTapGestures(
                        onTap = { pos ->
                            when (val h = hit(pos)) {
                                null -> Unit
                                -1 -> currentExpandedChange(!currentExpanded)
                                else -> currentWedgeTap(h)
                            }
                        },
                        onLongPress = { pos -> hit(pos)?.let { if (it == -1) currentHubLong() else currentWedgeLong(it) } },
                    )
                },
        ) {
            val c = center
            // Fixed guide arcs (do not rotate): ~60° each around 9 and 3 o'clock.
            if (orbitAlpha > 0f) {
                val r = ARC_R * wPx
                val stroke = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
                val tl = Offset(c.x - r, c.y - r)
                val sz = Size(r * 2, r * 2)
                drawArc(DialTokens.peachDim, 148f, 64f, false, tl, sz, alpha = orbitAlpha, style = stroke)
                drawArc(DialTokens.peachDim, -32f, 64f, false, tl, sz, alpha = orbitAlpha, style = stroke)
            }
            translate(c.x, c.y) {
                rotate(rotation.value, pivot = Offset.Zero) {
                    val wedgeAlpha = if (blurring()) 0.88f else 1f
                    wedgePaths.forEachIndexed { i, path ->
                        clipPath(path) {
                            drawDialImage(wedges.getOrNull(i), path.getBounds(), WEDGE_TONES[i % WEDGE_TONES.size], noiseBrush, wedgeAlpha)
                        }
                    }
                    val gap = 2.5.dp.toPx()
                    val sweep = 360f / wedgeCount
                    for (i in 0 until wedgeCount) {
                        val a = Math.toRadians((-90f + i * sweep).toDouble())
                        val dx = cos(a).toFloat()
                        val dy = sin(a).toFloat()
                        drawLine(
                            DialTokens.bg, Offset(dx * HUB_R * wPx, dy * HUB_R * wPx),
                            Offset(dx * (WEDGE_OUTER_R * wPx + 2f), dy * (WEDGE_OUTER_R * wPx + 2f)), gap,
                        )
                    }
                    clipPath(hubPath) { drawDialImage(hub, hubPath.getBounds(), DialTokens.peachDim, noiseBrush, 1f) }
                    drawCircle(DialTokens.bg, HUB_R * wPx, Offset.Zero, style = Stroke(gap * 1.2f))
                }
                // Theme-coloured rims so the wheel stands out from a wallpaper made of the same image.
                drawCircle(DialTokens.peach.copy(alpha = 0.55f), WEDGE_OUTER_R * wPx + 1.dp.toPx(), Offset.Zero, style = Stroke(1.5.dp.toPx()))
                drawCircle(DialTokens.peach.copy(alpha = 0.55f), HUB_R * wPx + 2.dp.toPx(), Offset.Zero, style = Stroke(1.2.dp.toPx()))
            }
            // Glass ring: while spinning, the orbit band turns into a translucent ring with bright
            // rims (the video's glassy edge), fading in and out with the spin speed.
            val glass = if (reduceMotion) 0f else ((speed() - 120f) / 900f).coerceIn(0f, 1f) * orbitAlpha
            if (glass > 0f) {
                val discR = iconDisc.toPx() / 2f
                val inner = WEDGE_OUTER_R * wPx + 3.dp.toPx()
                val outer = orbitRadius() + discR + 3.dp.toPx()
                val mid = (inner + outer) / 2f
                drawCircle(DialTokens.peach, mid, c, alpha = 0.07f * glass, style = Stroke(outer - inner))
                drawCircle(
                    androidx.compose.ui.graphics.Brush.sweepGradient(
                        listOf(Color.White.copy(alpha = 0.55f), DialTokens.peach.copy(alpha = 0.15f), Color.White.copy(alpha = 0.5f), DialTokens.peach.copy(alpha = 0.15f), Color.White.copy(alpha = 0.55f)),
                        c,
                    ),
                    outer, c, alpha = glass, style = Stroke(1.6.dp.toPx()),
                )
                drawCircle(DialTokens.peach, inner, c, alpha = 0.4f * glass, style = Stroke(1.dp.toPx()))
            }
            // Motion blur: while spinning fast, each icon smears into trailing copies; at top speed
            // they read as a continuous ring like the reference.
            val visible = orbitAlpha * orbitOut.value.coerceAtLeast(0.15f)
            if (blurring() && visible > 0f && orbit.isNotEmpty()) {
                val dir = if (spinVelocity > 0f) -1f else 1f
                val copies = (speed() / 180f).toInt().coerceIn(2, 9)
                val spread = (speed() / 60f).coerceIn(6f, step * 0.95f)
                val r = orbitRadius()
                val discR = iconDisc.toPx() / 2f
                for (i in orbit.indices) {
                    for (k in 1..copies) {
                        val lag = spread * k / copies
                        val ang = Math.toRadians((rotation.value + i * step - 90f + dir * lag).toDouble())
                        drawCircle(
                            DialTokens.peach, discR,
                            Offset(c.x + cos(ang).toFloat() * r, c.y + sin(ang).toFloat() * r),
                            alpha = 0.32f * (1f - (k - 1f) / copies) * visible,
                        )
                    }
                }
            }
        }

        // Orbit icons: real composables for tap / long-press / TalkBack, positioned in the layout phase.
        if (orbitAlpha > 0.01f) {
            val discPx = with(density) { iconDisc.roundToPx() }
            orbit.forEachIndexed { i, slot ->
                Box(
                    Modifier
                        .offset {
                            val boxPx = boxSize.roundToPx()
                            val r = orbitRadius()
                            val ang = Math.toRadians((rotation.value + i * step - 90f).toDouble())
                            IntOffset(
                                (boxPx / 2f + cos(ang).toFloat() * r - discPx / 2f).roundToInt(),
                                (boxPx / 2f + sin(ang).toFloat() * r - discPx / 2f).roundToInt(),
                            )
                        }
                        .graphicsLayer {
                            val out = orbitOut.value
                            alpha = orbitAlpha * out * (if (abs(spinVelocity) > 900f) 0.6f else 1f)
                            scaleX = 0.6f + 0.4f * out
                            scaleY = 0.6f + 0.4f * out
                        },
                ) {
                    AppIconButton(
                        slot.app, glyphSize = 34.dp, tint = DialTokens.peachDeep,
                        disc = DialTokens.peach, discSize = iconDisc,
                        onLongClick = { onOrbitLongPress(slot.slotIndex) },
                    )
                }
            }
        }
    }
}

private val WEDGE_TONES = listOf(
    Color(0xFF8F7A71), Color(0xFF5E4D46), Color(0xFFB59C91), Color(0xFF6F5C54), Color(0xFFA48A80),
    Color(0xFF4E403A), Color(0xFFC7AEA2), Color(0xFF7D6860), Color(0xFF9A8278), Color(0xFF5A4842),
    Color(0xFFB0968B), Color(0xFF66534B),
)

/** Crops [img] (aspect-filled, optionally zoomed into a region) into [bounds]; a toned tile while it loads. */
private fun DrawScope.drawDialImage(img: DialImage?, bounds: Rect, tone: Color, noise: ShaderBrush, alpha: Float) {
    val image = img?.bitmap
    if (image == null) {
        drawRect(tone, bounds.topLeft, bounds.size, alpha = alpha)
        drawRect(noise, bounds.topLeft, bounds.size, alpha = 0.09f * alpha)
        return
    }
    val dstAspect = bounds.width / bounds.height
    val srcAspect = image.width.toFloat() / image.height
    var sw = if (srcAspect > dstAspect) image.height * dstAspect else image.width.toFloat()
    var sh = if (srcAspect > dstAspect) image.height.toFloat() else image.width / dstAspect
    sw *= img.zoom
    sh *= img.zoom
    val sx = ((image.width - sw) * img.fx).coerceIn(0f, image.width - sw)
    val sy = ((image.height - sh) * img.fy).coerceIn(0f, image.height - sh)
    drawImage(
        image,
        srcOffset = IntOffset(sx.roundToInt(), sy.roundToInt()),
        srcSize = IntSize(sw.roundToInt().coerceAtLeast(1), sh.roundToInt().coerceAtLeast(1)),
        dstOffset = IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()),
        dstSize = IntSize(bounds.width.roundToInt(), bounds.height.roundToInt()),
        alpha = alpha,
    )
}

/** The bare wheel (hub + wedges, no orbit), used by the ambient intro. */
@Composable
fun DialWheel(unitW: Dp, rotationDeg: Float, wedgeCount: Int, hub: DialImage, wedges: List<DialImage>, modifier: Modifier = Modifier) {
    val wPx = with(LocalDensity.current) { unitW.toPx() }
    val noise = rememberNoise()
    val noiseBrush = remember(noise) { ShaderBrush(ImageShader(noise, TileMode.Repeated, TileMode.Repeated)) }
    val paths = remember(wPx, wedgeCount) {
        val sweep = 360f / wedgeCount
        List(wedgeCount) { i ->
            val start = -90f + i * sweep
            Path().apply {
                arcTo(Rect(Offset.Zero, WEDGE_OUTER_R * wPx), start, sweep, forceMoveTo = true)
                arcTo(Rect(Offset.Zero, HUB_R * wPx), start + sweep, -sweep, forceMoveTo = false)
                close()
            }
        }
    }
    val hubPath = remember(wPx) { Path().apply { addOval(Rect(Offset.Zero, HUB_R * wPx)) } }
    Canvas(modifier.size(unitW * WEDGE_OUTER_R * 2f)) {
        translate(center.x, center.y) {
            rotate(rotationDeg, pivot = Offset.Zero) {
                paths.forEachIndexed { i, p -> clipPath(p) { drawDialImage(wedges.getOrNull(i), p.getBounds(), WEDGE_TONES[i % WEDGE_TONES.size], noiseBrush, 1f) } }
                val gap = 2.5.dp.toPx()
                val sweep = 360f / wedgeCount
                for (i in 0 until wedgeCount) {
                    val a = Math.toRadians((-90f + i * sweep).toDouble())
                    drawLine(DialTokens.bg, Offset.Zero, Offset(cos(a).toFloat() * WEDGE_OUTER_R * wPx * 1.02f, sin(a).toFloat() * WEDGE_OUTER_R * wPx * 1.02f), gap)
                }
                clipPath(hubPath) { drawDialImage(hub, hubPath.getBounds(), DialTokens.peachDim, noiseBrush, 1f) }
                drawCircle(DialTokens.bg, HUB_R * wPx, Offset.Zero, style = Stroke(gap * 1.2f))
            }
        }
    }
}
