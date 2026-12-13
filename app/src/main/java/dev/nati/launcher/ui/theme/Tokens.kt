package dev.nati.launcher.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.nati.launcher.data.LauncherTheme

/**
 * The launcher's colours, read from the active [LauncherTheme]. [palette] is snapshot state, so anything that
 * reads these recomposes when the theme changes. It is kept in sync with settings by the application.
 */
object DialTokens {
    var palette by mutableStateOf(LauncherTheme.CLASSIC)

    val bg: Color get() = Color(palette.bg)
    val peach: Color get() = Color(palette.ink)
    val peachDim: Color get() = Color(palette.dim)
    val peachDeep: Color get() = Color(palette.deep)
    val toneDark: Color get() = Color(palette.surface)
    /** Disc behind themed (tinted) icons: a few steps above the background. */
    val iconDisc: Color get() = lerp(bg, peach, 0.2f)
    val searchBg: Color get() = Color(palette.search)
}
