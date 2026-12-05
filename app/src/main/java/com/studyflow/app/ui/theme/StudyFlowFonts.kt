package com.studyflow.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.studyflow.app.R

/**
 * StudyFlow's two font families. Each is ONE variable font file (all weights inside), bundled in
 * `res/font` so the app works offline. Both are SIL Open Font License 1.1, see THIRD_PARTY_LICENSES.md.
 *
 *  - [Latin]: Manrope, for English and French.
 *  - [Arabic]: Vazirmatn, for Arabic. It also contains Latin letters and digits, so brand names and
 *    numbers inside Arabic screens stay in the same family.
 *
 * Only the weights the type scale uses are declared. Variable-font weights need Android 8 (API 26),
 * which is our minSdk.
 */
object StudyFlowFonts {
    /** The weights the type scale may use. A unit test keeps the scale inside this set. */
    val weights: List<FontWeight> = listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
    )

    val Latin: FontFamily = variableFamily(R.font.manrope_variable)
    val Arabic: FontFamily = variableFamily(R.font.vazirmatn_variable)

    private fun variableFamily(resId: Int): FontFamily = FontFamily(
        weights.map { weight ->
            Font(
                resId = resId,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )
}
