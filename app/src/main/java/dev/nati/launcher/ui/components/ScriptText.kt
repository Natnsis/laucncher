package dev.nati.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import dev.nati.launcher.ui.theme.Fonts

/**
 * Handwritten script word that "draws itself" with a left→right clip reveal over 900 ms each time
 * [revealKey] changes (page enter).
 */
@Composable
fun ScriptText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    revealKey: Any?,
    modifier: Modifier = Modifier,
    family: androidx.compose.ui.text.font.FontFamily = Fonts.Signature,
) {
    val progress = remember { Animatable(0f) }
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(revealKey, text) {
        if (reduceMotion) { progress.snapTo(1f); return@LaunchedEffect }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = LinearOutSlowInEasing))
    }
    Text(
        text,
        style = TextStyle(fontFamily = family, fontSize = fontSize, color = color),
        softWrap = false,
        modifier = modifier.drawWithContent {
            clipRect(right = size.width * progress.value) { this@drawWithContent.drawContent() }
        },
    )
}
