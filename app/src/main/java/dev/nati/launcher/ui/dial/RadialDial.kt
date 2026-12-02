package dev.nati.launcher.ui.dial

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.drawscope.scale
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

/** Geometry as fractions of the screen width W (spec §5.2). */
private const val HUB_R = 0.13f
private const val WEDGE_OUTER_R = 0.28f
private const val ORBIT_R = 0.355f
private const val ARC_R = 0.40f

class OrbitSlot(val slotIndex: Int, val app: AppEntry)

/**
 * Hub + wedge ring + icon orbit + guide arcs. The disk (hub, wedges, orbit) rotates as one under drag,
 * flings with exponential decay and snaps an icon to 12 o'clock. [orbitAlpha] fades orbit and arcs
 * (Dial page 2 shows only hub + wedges).
 */
@Composable
fun RadialDial(
    unitW: Dp,
    boxSize: Dp,
    geometryScale: Float,
    orbitAlpha: Float,
    rotation: Animatable<Float, AnimationVector1D>,
    wedgeCount: Int,
    hubImage: ImageBitmap?,
    wedgeImages: List<ImageBitmap?>,
    orbit: List<OrbitSlot>,
    onHubTap: () -> Unit,
    onHubLongPress: () -> Unit,
    onWedgeTap: (Int) -> Unit,
    onWedgeLongPress: (Int) -> Unit,
    onOrbitLongPress: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val noise = rememberNoise()
    val noiseBrush = remember(noise) { ShaderBrush(ImageShader(noise, TileMode.Repeated, TileMode.Repeated)) }

    var dragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    val dialScale by animateFloatAsState(if (dragging) 1.04f else 1f, spring(0.7f, 400f), label = "dialScale")

    val orbitCount = orbit.size.coerceAtLeast(1)
    val step = 360f / orbitCount
    val wPx = with(density) { unitW.toPx() }
    val iconDisc = 26.dp

    val currentStep by rememberUpdatedState(step)
    val currentHubTap by rememberUpdatedState(onHubTap)
    val currentHubLong by rememberUpdatedState(onHubLongPress)
    val currentWedgeTap by rememberUpdatedState(onWedgeTap)
    val currentWedgeLong by rememberUpdatedState(onWedgeLongPress)
    val currentWedgeCount by rememberUpdatedState(wedgeCount)
    val currentScale by rememberUpdatedState(geometryScale)

    // Haptic tick each time an orbit slot passes 12 o'clock.
    LaunchedEffect(step) {
        var last = Int.MIN_VALUE
        snapshotFlow { floor((rotation.value + step / 2f) / step).toInt() }.collect { idx ->
            if (last != Int.MIN_VALUE && idx != last && orbitAlpha > 0.5f) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            last = idx
        }
    }

    // Unit-scale wedge paths around (0,0); scaled/rotated at draw time so nothing allocates per frame.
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

    val fast = abs(dragVelocity) > 300f && !reduceMotion

    Box(
        modifier
            .size(boxSize)
            .pointerInput(wPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val reach = (ORBIT_R * wPx + 24.dp.toPx()) * currentScale
                    if ((down.position - center).getDistance() > reach) return@awaitEachGesture
                    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        ?: return@awaitEachGesture
                    dragging = true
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
                        dragVelocity = tracker.calculateVelocity()
                        scope.launch { rotation.snapTo(accum) }
                        change.consume()
                    }
                    dragging = false
                    // Ghost trails read dragVelocity; keep it updated through decay + snap, then zero it.
                    val velocity = tracker.calculateVelocity().coerceIn(-2400f, 2400f)
                    scope.launch {
                        if (!reduceMotion && abs(velocity) > 40f) {
                            rotation.animateDecay(velocity, exponentialDecay(frictionMultiplier = 1.6f)) {
                                dragVelocity = this.velocity
                            }
                        }
                        val s = currentStep
                        val target = (rotation.value / s).roundToInt() * s
                        rotation.animateTo(target, if (reduceMotion) spring(1f, 10_000f) else spring(0.7f, 300f)) {
                            dragVelocity = this.velocity
                        }
                        dragVelocity = 0f
                    }
                }
            },
    ) {
        Canvas(
            Modifier
                .size(boxSize)
                .pointerInput(wPx) {
                    fun hit(pos: Offset): Int? {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val v = pos - center
                        val r = v.getDistance() / (currentScale * dialScale)
                        if (r <= HUB_R * wPx) return -1
                        if (r > WEDGE_OUTER_R * wPx) return null
                        var local = (v.angleDegrees() + 90f - rotation.value) % 360f
                        if (local < 0f) local += 360f
                        return (local / (360f / currentWedgeCount)).toInt().coerceIn(0, currentWedgeCount - 1)
                    }
                    detectTapGestures(
                        onTap = { pos -> hit(pos)?.let { if (it == -1) currentHubTap() else currentWedgeTap(it) } },
                        onLongPress = { pos -> hit(pos)?.let { if (it == -1) currentHubLong() else currentWedgeLong(it) } },
                    )
                },
        ) {
            val c = center
            // Fixed guide arcs (do not rotate).
            if (orbitAlpha > 0f) {
                val r = ARC_R * wPx * geometryScale
                val stroke = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
                val tl = Offset(c.x - r, c.y - r)
                val sz = Size(r * 2, r * 2)
                drawArc(DialTokens.peachDim, 120f, 120f, false, tl, sz, alpha = orbitAlpha, style = stroke)
                drawArc(DialTokens.peachDim, -60f, 120f, false, tl, sz, alpha = orbitAlpha, style = stroke)
            }
            translate(c.x, c.y) {
                scale(geometryScale * dialScale, pivot = Offset.Zero) {
                    rotate(rotation.value, pivot = Offset.Zero) {
                        val gap = 3.dp.toPx() / (geometryScale * dialScale)
                        wedgePaths.forEachIndexed { i, path ->
                            drawSector(path, wedgeImages.getOrNull(i), i, noiseBrush, if (fast) 0.85f else 1f)
                        }
                        // 3dp background-coloured separators and hub border.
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
                        clipPath(hubPath) { drawImageOrTone(hubImage, hubPath.getBounds(), DialTokens.peachDim.copy(alpha = 0.55f), noiseBrush, 1f) }
                        drawCircle(DialTokens.bg, HUB_R * wPx, Offset.Zero, style = Stroke(gap))
                    }
                }
            }
            // Motion-blur ghosts trailing each orbit icon while spinning fast.
            if (fast && orbitAlpha > 0f) {
                val dir = if (dragVelocity > 0f) -1f else 1f
                val r = ORBIT_R * wPx * geometryScale * dialScale
                val discR = iconDisc.toPx() / 2f
                for (i in orbit.indices) {
                    for ((lag, a) in GHOSTS) {
                        val ang = Math.toRadians((rotation.value + i * step - 90f + dir * lag).toDouble())
                        drawCircle(
                            DialTokens.peach, discR,
                            Offset(c.x + cos(ang).toFloat() * r, c.y + sin(ang).toFloat() * r),
                            alpha = a * orbitAlpha,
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
                            val r = ORBIT_R * wPx * geometryScale * dialScale
                            val ang = Math.toRadians((rotation.value + i * step - 90f).toDouble())
                            IntOffset(
                                (boxPx / 2f + cos(ang).toFloat() * r - discPx / 2f).roundToInt(),
                                (boxPx / 2f + sin(ang).toFloat() * r - discPx / 2f).roundToInt(),
                            )
                        }
                        .graphicsLayer { alpha = orbitAlpha },
                ) {
                    AppIconButton(
                        slot.app, glyphSize = 14.dp, tint = DialTokens.peachDeep,
                        disc = DialTokens.peach, discSize = iconDisc,
                        onLongClick = { onOrbitLongPress(slot.slotIndex) },
                    )
                }
            }
        }
    }
}

private val GHOSTS = listOf(4f to 0.35f, 8f to 0.15f)

private val WEDGE_TONES = listOf(
    Color(0xFF8F7A71), Color(0xFF5E4D46), Color(0xFFB59C91), Color(0xFF6F5C54), Color(0xFFA48A80),
    Color(0xFF4E403A), Color(0xFFC7AEA2), Color(0xFF7D6860), Color(0xFF9A8278), Color(0xFF5A4842),
    Color(0xFFB0968B), Color(0xFF66534B),
)

private fun DrawScope.drawSector(path: Path, image: ImageBitmap?, index: Int, noise: ShaderBrush, alpha: Float) {
    clipPath(path) {
        drawImageOrTone(image, path.getBounds(), WEDGE_TONES[index % WEDGE_TONES.size], noise, alpha)
    }
}

/** Center-crops [image] into [bounds]; without an image, a solid tone with subtle grain. */
private fun DrawScope.drawImageOrTone(image: ImageBitmap?, bounds: Rect, tone: Color, noise: ShaderBrush, alpha: Float) {
    if (image == null) {
        drawRect(tone, bounds.topLeft, bounds.size, alpha = alpha)
        drawRect(noise, bounds.topLeft, bounds.size, alpha = 0.09f * alpha)
        return
    }
    val dstAspect = bounds.width / bounds.height
    val srcAspect = image.width.toFloat() / image.height
    val (sw, sh) = if (srcAspect > dstAspect) (image.height * dstAspect).toInt() to image.height
    else image.width to (image.width / dstAspect).toInt()
    drawImage(
        image,
        srcOffset = IntOffset((image.width - sw) / 2, (image.height - sh) / 2),
        srcSize = IntSize(sw.coerceAtLeast(1), sh.coerceAtLeast(1)),
        dstOffset = IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()),
        dstSize = IntSize(bounds.width.roundToInt(), bounds.height.roundToInt()),
        alpha = alpha,
    )
}
