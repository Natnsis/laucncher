package dev.nati.launcher.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import dev.nati.launcher.R

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

object Fonts {
    val Poppins = FontFamily(
        Font(R.font.poppins_extralight, FontWeight.ExtraLight),
        Font(R.font.poppins_regular, FontWeight.Normal),
        Font(R.font.poppins_medium, FontWeight.Medium),
        Font(R.font.poppins_semibold, FontWeight.SemiBold),
        Font(R.font.poppins_bold, FontWeight.Bold),
    )

    /** Display face for "WELCOME", "Good Afternoon", "Have a good". */
    val Montserrat = FontFamily(
        variable(R.font.montserrat_variable, 500),
        variable(R.font.montserrat_variable, 800),
        variable(R.font.montserrat_variable, 900),
    )

    val SairaSemiCondensed = FontFamily(Font(R.font.saira_semicondensed_semibold, FontWeight.SemiBold))

    val SairaCondensed = FontFamily(
        Font(R.font.saira_condensed_medium, FontWeight.Medium),
        Font(R.font.saira_condensed_bold, FontWeight.Bold),
    )

    /** Tall condensed clock face for Dial. */
    val BigShoulders = FontFamily(
        variable(R.font.big_shoulders_display, 400),
        variable(R.font.big_shoulders_display, 700),
        variable(R.font.big_shoulders_display, 800),
    )

    /** Handwritten signature scripts. */
    val Signature = FontFamily(Font(R.font.mrs_saint_delafield))
    val Allison = FontFamily(Font(R.font.allison))
}
