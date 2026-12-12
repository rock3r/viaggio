package dev.viaggio

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

object Faces {
    @OptIn(ExperimentalTextApi::class)
    private fun variable(res: Int, max: Int = 900) = FontFamily(
        (300..max step 100).map {
            Font(res, weight = FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
        }
    )
    val sans = variable(R.font.manrope, 800)
    val slab = variable(R.font.fraunces)
    val human = variable(R.font.outfit)
    val condensed = FontFamily(
        Font(R.font.barlow_regular),
        Font(R.font.barlow_bold, FontWeight.Bold),
        Font(R.font.barlow_black, FontWeight.Black)
    )
    val mono = FontFamily(Font(R.font.plex_regular), Font(R.font.plex_bold, FontWeight.Bold))
}
