package dev.nati.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.nati.launcher.data.ClockStyle
import dev.nati.launcher.ui.theme.Fonts

/** Glyph boxes hug the digits, so faces of different fonts stack and centre the same way. */
private val Tight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

/**
 * The time in one of the [ClockStyle] faces. [scale] 1 is the home-screen size; the lock screen draws
 * it larger. [accent] colours the divider of the Dial and Stacked faces.
 */
@Composable
fun ClockFace(
    style: ClockStyle,
    hour: Int,
    minute: Int,
    color: Color,
    accent: Color = color,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val hh = "%02d".format(hour)
    val mm = "%02d".format(minute)
    when (style) {
        // Bold condensed digits around a slanted bar.
        ClockStyle.DIAL -> {
            val text = TextStyle(fontFamily = Fonts.SairaCondensed, fontWeight = FontWeight.Bold, fontSize = (118 * scale).sp, color = color)
            Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                Text(hh, style = text)
                Spacer(Modifier.width((13 * scale).dp))
                Box(Modifier.size((7 * scale).dp, (30 * scale).dp).rotate(14f).clip(RoundedCornerShape((2 * scale).dp)).background(accent))
                Spacer(Modifier.width((13 * scale).dp))
                Text(mm, style = text)
            }
        }
        // Heavy rounded sans on one line: "12:52".
        ClockStyle.ROUNDED -> Text(
            "$hh:$mm",
            modifier = modifier,
            style = TextStyle(
                fontFamily = Fonts.Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = (88 * scale).sp,
                letterSpacing = (-0.03).em,
                lineHeight = 1.em,
                lineHeightStyle = Tight,
                color = color,
            ),
        )
        // Hours over minutes, widely tracked, with a short accent dash between.
        ClockStyle.STACKED -> {
            val text = TextStyle(
                fontFamily = Fonts.Poppins,
                fontWeight = FontWeight.Normal,
                fontSize = (78 * scale).sp,
                letterSpacing = 0.32.em,
                lineHeight = 1.em,
                lineHeightStyle = Tight,
                color = color,
            )
            Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((10 * scale).dp)) {
                // Tracking also pads the last glyph; nudge right so the pair stays optically centred.
                Text(hh, style = text, modifier = Modifier.padding(start = (0.32f * 78 * scale).dp))
                Box(Modifier.size((22 * scale).dp, (7 * scale).dp).clip(CircleShape).background(accent))
                Text(mm, style = text, modifier = Modifier.padding(start = (0.32f * 78 * scale).dp))
            }
        }
        // Tall, narrow digits with round colon dots: "9:41".
        ClockStyle.TALL -> {
            val text = TextStyle(
                fontFamily = Fonts.BigShoulders,
                fontWeight = FontWeight.Normal,
                fontSize = (150 * scale).sp,
                lineHeight = 1.em,
                lineHeightStyle = Tight,
                color = color,
            )
            Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                Text(hh, style = text)
                Column(
                    Modifier.padding(horizontal = (7 * scale).dp),
                    verticalArrangement = Arrangement.spacedBy((30 * scale).dp),
                ) {
                    repeat(2) { Box(Modifier.size((11 * scale).dp).clip(CircleShape).background(color)) }
                }
                Text(mm, style = text)
            }
        }
    }
}
