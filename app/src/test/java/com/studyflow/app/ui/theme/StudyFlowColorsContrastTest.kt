package com.studyflow.app.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the real semantic foreground/background pairs the app uses against WCAG 2.x:
 *  - text pairs need 4.5:1 (AA, normal text),
 *  - borders, focus rings and graphical objects need 3:1 (AA, non-text).
 * Pairs are listed per theme, so a token change that breaks readability fails the build.
 */
class StudyFlowColorsContrastTest {

    private class Check(val name: String, val foreground: Color, val background: Color, val minimum: Double)

    private fun argb(color: Color): Int = (color.value shr 32).toInt()

    private fun channel(value: Int): Double {
        val c = value / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val bits = argb(color)
        return 0.2126 * channel((bits shr 16) and 0xFF) +
            0.7152 * channel((bits shr 8) and 0xFF) +
            0.0722 * channel(bits and 0xFF)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun pairsFor(c: StudyFlowColors): List<Check> {
        val surfaces = listOf("background" to c.background, "surface" to c.surface, "surfaceHigh" to c.surfaceHigh)
        val text = listOf(
            "textPrimary" to c.textPrimary,
            "textSecondary" to c.textSecondary,
            "textTertiary" to c.textTertiary,
            "primary" to c.primary,
            "accent" to c.accent,
            "success" to c.success,
            "warning" to c.warning,
            "error" to c.error,
        )
        val result = mutableListOf<Check>()
        for ((fgName, fg) in text) for ((bgName, bg) in surfaces) {
            result += Check("$fgName on $bgName", fg, bg, 4.5)
        }
        for ((bgName, bg) in surfaces) {
            result += Check("outline on $bgName", c.outline, bg, 3.0)
            result += Check("focusRing on $bgName", c.focusRing, bg, 3.0)
        }
        result += Check("white label on button gradient start", c.onGradientButton, c.buttonGradientStart, 4.5)
        result += Check("white label on button gradient end", c.onGradientButton, c.buttonGradientEnd, 4.5)
        // Content drawn on filled brand/status colors by the Material mapping (see toMaterialColorScheme).
        val onFilled = c.toMaterialColorScheme().onPrimary
        for ((name, fill) in listOf("primary" to c.primary, "accent" to c.accent, "error" to c.error)) {
            result += Check("onFilled on $name", onFilled, fill, 4.5)
        }
        return result
    }

    private fun assertAllPass(c: StudyFlowColors) {
        val failures = pairsFor(c)
            .map { it to ratio(it.foreground, it.background) }
            .filter { (pair, value) -> value < pair.minimum }
            .map { (pair, value) -> "${pair.name}: %.2f < %.1f".format(value, pair.minimum) }
        assertTrue("Contrast failures (dark=${c.isDark}): $failures", failures.isEmpty())
    }

    @Test
    fun darkThemeMeetsWcagAa() = assertAllPass(DarkStudyFlowColors)

    @Test
    fun lightThemeMeetsWcagAa() = assertAllPass(LightStudyFlowColors)

    @Test
    fun darkSubjectColorsAreVisibleOnDarkSurfaces() {
        // 3:1 for graphical objects. On the light theme some subject hues are below 3:1 on white,
        // which is why a subject is always shown with its name or icon, never by color alone.
        val failures = SubjectColors.filter { ratio(it, DarkStudyFlowColors.surface) < 3.0 }
        assertTrue("Subject colors below 3:1 on dark surface: $failures", failures.isEmpty())
    }

    @Test
    fun hasEightDistinctSubjectColors() {
        assertEquals(8, SubjectColors.distinct().size)
    }

    @Test
    fun contrastHelperMatchesKnownValues() {
        assertEquals(0xFF123456.toInt(), argb(Color(0xFF123456)))
        assertEquals(21.0, ratio(Color.Black, Color.White), 0.01)
        assertEquals(1.0, ratio(Color.White, Color.White), 0.0001)
    }
}
