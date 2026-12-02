package dev.nati.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nati.launcher.ui.theme.Fonts
import dev.nati.launcher.ui.theme.MonolithTokens

/** White capsule with "Search Now" and a black arrow circle (Monolith page 0, Mist). Fills its parent. */
@Composable
fun SearchPill(onOpenSearch: () -> Unit, onArrow: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(MonolithTokens.pillBg)
            .clickable(onClick = onOpenSearch),
    ) {
        Text(
            "Search Now",
            style = TextStyle(fontFamily = Fonts.Poppins, fontSize = 10.sp, color = Color(0xFF333333)),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp),
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 5.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(MonolithTokens.arrowCircle)
                .clickable(onClick = onArrow),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Search the web", tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}
