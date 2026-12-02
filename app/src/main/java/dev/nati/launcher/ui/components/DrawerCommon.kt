package dev.nati.launcher.ui.components

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

/**
 * Closes a drawer on a downward swipe: directly on non-scrolling areas, and as overscroll when an inner
 * list is already at its top.
 */
@Composable
fun Modifier.swipeDownToClose(onClose: () -> Unit): Modifier {
    val close by rememberUpdatedState(onClose)
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val connection = remember(threshold) {
        object : NestedScrollConnection {
            var overscroll = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    overscroll += available.y
                    if (overscroll > threshold) { overscroll = 0f; close() }
                } else if (consumed.y != 0f) {
                    overscroll = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                overscroll = 0f
                return Velocity.Zero
            }
        }
    }
    return this
        .nestedScroll(connection)
        .pointerInput(Unit) {
            var total = 0f
            detectVerticalDragGestures(
                onDragStart = { total = 0f },
                onVerticalDrag = { _, dy -> total += dy },
                onDragEnd = { if (total > threshold) close() },
            )
        }
}
