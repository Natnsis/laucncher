package dev.nati.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.nati.launcher.ui.theme.MistTokens

enum class MusicButtonStyle { OUTLINE_DARK, GLASS }

/** 40dp circle play/pause: Monolith = 1.5dp dark outline, Mist = translucent green-grey fill + light ring. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MusicCircleButton(
    playing: Boolean,
    style: MusicButtonStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (fill, ring, ringWidth, icon) = when (style) {
        MusicButtonStyle.OUTLINE_DARK -> listOf(Color.Transparent, Color(0xFF141414), 1.5f, Color(0xFF141414))
        MusicButtonStyle.GLASS -> listOf(MistTokens.musicBtn.copy(alpha = 0.55f), MistTokens.musicRing, 2f, Color.White)
    }
    Box(
        modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(fill as Color)
            .border((ringWidth as Float).dp, ring as Color, CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = icon as Color,
            modifier = Modifier.size(if (style == MusicButtonStyle.GLASS) 22.dp else 20.dp),
        )
    }
}
