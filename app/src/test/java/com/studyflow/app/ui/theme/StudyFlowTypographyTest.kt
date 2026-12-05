package com.studyflow.app.ui.theme

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import com.studyflow.app.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyFlowTypographyTest {

    private val latin = StudyFlowTypography.Latin
    private val arabic = StudyFlowTypography.Arabic

    private val TextUnit.sp: Float
        get() {
            assertEquals("Sizes must be in sp so they follow the user's font setting", TextUnitType.Sp, type)
            return value
        }

    @Test
    fun englishAndFrenchUseTheLatinScaleAndArabicUsesTheArabicScale() {
        assertSame(latin, StudyFlowTypography.forLanguage(AppLanguage.English))
        assertSame(latin, StudyFlowTypography.forLanguage(AppLanguage.French))
        assertSame(arabic, StudyFlowTypography.forLanguage(AppLanguage.Arabic))
    }

    @Test
    fun everySupportedLanguageHasAScale() {
        AppLanguage.entries.forEach { StudyFlowTypography.forLanguage(it) }
    }

    @Test
    fun eachScaleUsesOnlyItsOwnFontFamily() {
        assertNotEquals(StudyFlowFonts.Latin, StudyFlowFonts.Arabic)
        latin.roles.forEach { (name, style) -> assertEquals("latin.$name", StudyFlowFonts.Latin, style.fontFamily) }
        arabic.roles.forEach { (name, style) -> assertEquals("arabic.$name", StudyFlowFonts.Arabic, style.fontFamily) }
    }

    @Test
    fun onlyWeightsThatTheFontFamiliesDeclareAreUsed() {
        val allowed = StudyFlowFonts.weights.toSet()
        listOf(latin, arabic).forEach { scale ->
            scale.roles.forEach { (name, style) -> assertTrue("$name uses ${style.fontWeight}", style.fontWeight in allowed) }
        }
    }

    @Test
    fun noTextIsSmallerThanTwelveSp() {
        listOf(latin, arabic).forEach { scale ->
            scale.roles.forEach { (name, style) -> assertTrue("$name is ${style.fontSize.sp} sp", style.fontSize.sp >= 12f) }
        }
    }

    @Test
    fun readingTextIsAtLeastSixteenSpInLatinAndSeventeenInArabic() {
        assertTrue(latin.body.fontSize.sp >= 16f)
        assertTrue(arabic.body.fontSize.sp >= 17f)
    }

    @Test
    fun lineHeightsAreComfortable() {
        val textRoles = listOf("body", "bodySecondary", "label", "button", "caption", "micro")
        textRoles.forEach { role ->
            val l = latin.roles.getValue(role)
            assertTrue("latin.$role ratio", l.lineHeight.sp / l.fontSize.sp >= 1.3f)
        }
        // Arabic letters carry marks above and below the line, so every text role gets more room.
        // Number roles only show digits (no marks), so the large ones may be a little tighter.
        arabic.roles.forEach { (name, style) ->
            val minimum = if (name.startsWith("number")) 1.1f else 1.15f
            assertTrue("arabic.$name ratio", style.lineHeight.sp / style.fontSize.sp >= minimum)
        }
        textRoles.forEach { role ->
            val a = arabic.roles.getValue(role)
            assertTrue("arabic.$role ratio", a.lineHeight.sp / a.fontSize.sp >= 1.4f)
        }
    }

    @Test
    fun arabicIsNeverSmallerOrTighterThanLatinForTheSameRole() {
        latin.roles.forEach { (name, l) ->
            val a = arabic.roles.getValue(name)
            assertTrue("$name size", a.fontSize.sp >= l.fontSize.sp)
            assertTrue("$name line height", a.lineHeight.sp >= l.lineHeight.sp)
        }
    }

    @Test
    fun arabicNeverUsesLetterSpacingBecauseItBreaksJoinedLetters() {
        arabic.roles.forEach { (name, style) -> assertEquals("arabic.$name", 0f, style.letterSpacing.sp, 0f) }
    }

    @Test
    fun noRoleUsesItalicOrForcedTextDirection() {
        listOf(latin, arabic).forEach { scale ->
            scale.roles.forEach { (name, style) ->
                assertTrue("$name italic", style.fontStyle == null || style.fontStyle == FontStyle.Normal)
                // Left unset so text direction follows the content and the layout direction (RTL works).
                assertTrue("$name textDirection", style.textDirection.toString().contains("Unspecified"))
                assertTrue("$name textAlign", style.textAlign == TextAlign.Unspecified)
            }
        }
    }

    @Test
    fun lineHeightsNeverTrimSoAccentsAndArabicMarksAreNotClipped() {
        listOf(latin, arabic).forEach { scale ->
            scale.roles.forEach { (name, style) ->
                assertEquals("$name", androidx.compose.ui.text.style.LineHeightStyle.Trim.None, style.lineHeightStyle?.trim)
            }
        }
    }

    @Test
    fun numericRolesUseTabularFiguresAndTextRolesDoNot() {
        listOf(latin, arabic).forEach { scale ->
            scale.roles.forEach { (name, style) ->
                if (name.startsWith("number")) assertEquals("$name", "tnum", style.fontFeatureSettings)
                else assertNull("$name", style.fontFeatureSettings)
            }
        }
    }

    @Test
    fun scalesGrowFromCaptionToDisplay() {
        listOf(latin, arabic).forEach { s ->
            val sizes = listOf(s.caption, s.bodySecondary, s.body, s.sectionHeading, s.title, s.screenTitle, s.display).map { it.fontSize.sp }
            assertTrue("sizes $sizes", sizes.zipWithNext().all { (a, b) -> a <= b })
        }
    }

    @Test
    fun materialSlotsMapToTheStudyFlowRoles() {
        val m = latin.toMaterialTypography()

        assertEquals(latin.display, m.displaySmall)
        assertEquals(latin.screenTitle, m.headlineLarge)
        assertEquals(latin.sectionHeading, m.titleMedium)
        assertEquals(latin.body, m.bodyLarge)
        assertEquals(latin.bodySecondary, m.bodyMedium)
        assertEquals(latin.caption, m.bodySmall)
        assertEquals(latin.button, m.labelLarge)
        assertEquals(latin.micro, m.labelSmall)
        assertEquals(arabic.body, arabic.toMaterialTypography().bodyLarge)
    }
}
