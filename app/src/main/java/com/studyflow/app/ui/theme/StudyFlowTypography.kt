package com.studyflow.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.studyflow.app.domain.model.AppLanguage

/**
 * The StudyFlow type scale: named roles, not raw sizes. Screens ask for a role
 * (`StudyFlowTheme.typography.sectionHeading`) or use the Material slot it is mapped to.
 *
 * There are two complete tables, one per script:
 *  - Latin (English, French): Manrope.
 *  - Arabic: Vazirmatn. Sizes are about 1 to 2 sp larger and lines are taller, because Arabic letters
 *    look smaller at the same size and carry marks above and below the line. Arabic NEVER uses letter
 *    spacing: it would break the joined letters.
 *
 * All sizes are in `sp`, so they follow the user's font-size setting. The smallest text is 12 sp.
 * Line heights never trim (`Trim.None`) so Arabic marks and French accents are not clipped.
 */
@Immutable
data class StudyFlowTypography(
    val family: FontFamily,
    /** Hero headings, onboarding, empty states. */
    val display: TextStyle,
    /** The title of a screen. */
    val screenTitle: TextStyle,
    /** The title of a card or sheet. */
    val title: TextStyle,
    /** A heading that starts a section of a screen. */
    val sectionHeading: TextStyle,
    /** Main reading text. */
    val body: TextStyle,
    /** Supporting text, descriptions, list details. */
    val bodySecondary: TextStyle,
    /** Names of fields, chips, tabs and small headings. */
    val label: TextStyle,
    /** Text inside buttons. */
    val button: TextStyle,
    /** Hints, timestamps and footnotes. */
    val caption: TextStyle,
    /** The smallest text allowed (12 sp or more): badges and counters. */
    val micro: TextStyle,
    /** Numbers use tabular figures so digits never jitter while they change. */
    val numberHero: TextStyle,
    val numberLarge: TextStyle,
    val numberMedium: TextStyle,
    val numberSmall: TextStyle,
) {
    /** Every role, for tests and previews. */
    val roles: Map<String, TextStyle>
        get() = mapOf(
            "display" to display, "screenTitle" to screenTitle, "title" to title,
            "sectionHeading" to sectionHeading, "body" to body, "bodySecondary" to bodySecondary,
            "label" to label, "button" to button, "caption" to caption, "micro" to micro,
            "numberHero" to numberHero, "numberLarge" to numberLarge,
            "numberMedium" to numberMedium, "numberSmall" to numberSmall,
        )

    /** Maps the roles onto Material 3's slots so stock Material components use the StudyFlow type. */
    fun toMaterialTypography(): Typography = Typography(
        displayLarge = display,
        displayMedium = display,
        displaySmall = display,
        headlineLarge = screenTitle,
        headlineMedium = screenTitle,
        headlineSmall = title,
        titleLarge = title,
        titleMedium = sectionHeading,
        titleSmall = label,
        bodyLarge = body,
        bodyMedium = bodySecondary,
        bodySmall = caption,
        labelLarge = button,
        labelMedium = label,
        labelSmall = micro,
    )

    companion object {
        fun forLanguage(language: AppLanguage): StudyFlowTypography = when (language) {
            AppLanguage.English, AppLanguage.French -> Latin
            AppLanguage.Arabic -> Arabic
        }

        private val NoTrim = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        )

        private fun style(
            family: FontFamily,
            weight: FontWeight,
            size: Int,
            line: Int,
            spacing: Double = 0.0,
            tabular: Boolean = false,
        ) = TextStyle(
            fontFamily = family,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = line.sp,
            letterSpacing = spacing.sp,
            lineHeightStyle = NoTrim,
            fontFeatureSettings = if (tabular) "tnum" else null,
        )

        /** English and French (Manrope). */
        val Latin: StudyFlowTypography = StudyFlowFonts.Latin.let { f ->
            StudyFlowTypography(
                family = f,
                display = style(f, FontWeight.Bold, 34, 40, -0.3),
                screenTitle = style(f, FontWeight.Bold, 28, 34, -0.2),
                title = style(f, FontWeight.SemiBold, 22, 28),
                sectionHeading = style(f, FontWeight.SemiBold, 18, 24),
                body = style(f, FontWeight.Normal, 16, 24),
                bodySecondary = style(f, FontWeight.Normal, 14, 20, 0.1),
                label = style(f, FontWeight.SemiBold, 14, 20, 0.1),
                button = style(f, FontWeight.SemiBold, 15, 20, 0.1),
                caption = style(f, FontWeight.Normal, 13, 18, 0.2),
                micro = style(f, FontWeight.SemiBold, 12, 16, 0.4),
                numberHero = style(f, FontWeight.SemiBold, 56, 60, -0.5, tabular = true),
                numberLarge = style(f, FontWeight.Bold, 32, 38, -0.2, tabular = true),
                numberMedium = style(f, FontWeight.SemiBold, 20, 26, tabular = true),
                numberSmall = style(f, FontWeight.SemiBold, 14, 20, tabular = true),
            )
        }

        /** Arabic (Vazirmatn). No letter spacing anywhere, larger sizes, taller lines. */
        val Arabic: StudyFlowTypography = StudyFlowFonts.Arabic.let { f ->
            StudyFlowTypography(
                family = f,
                display = style(f, FontWeight.Bold, 36, 48),
                screenTitle = style(f, FontWeight.Bold, 30, 42),
                title = style(f, FontWeight.SemiBold, 24, 34),
                sectionHeading = style(f, FontWeight.SemiBold, 20, 30),
                body = style(f, FontWeight.Normal, 17, 28),
                bodySecondary = style(f, FontWeight.Normal, 15, 24),
                label = style(f, FontWeight.SemiBold, 15, 22),
                button = style(f, FontWeight.SemiBold, 16, 24),
                caption = style(f, FontWeight.Normal, 14, 22),
                micro = style(f, FontWeight.SemiBold, 13, 20),
                numberHero = style(f, FontWeight.SemiBold, 56, 64, tabular = true),
                numberLarge = style(f, FontWeight.Bold, 32, 42, tabular = true),
                numberMedium = style(f, FontWeight.SemiBold, 20, 28, tabular = true),
                numberSmall = style(f, FontWeight.SemiBold, 15, 22, tabular = true),
            )
        }
    }
}
