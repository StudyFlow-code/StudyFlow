package com.studyflow.app.ui.components

import androidx.compose.ui.graphics.Color
import com.studyflow.app.ui.theme.DarkStudyFlowColors
import com.studyflow.app.ui.theme.LightStudyFlowColors
import com.studyflow.app.ui.theme.StudyFlowColors
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks what every component variant and state draws, in both themes, without a device:
 * contrast (WCAG 2.x: 4.5:1 for text, 3:1 for borders and focus rings), touch-target sizes and the progress
 * rules. The composables draw exactly what these spec functions return.
 */
class ComponentSpecsTest {

    private val themes = listOf("dark" to DarkStudyFlowColors, "light" to LightStudyFlowColors)

    private fun channel(value: Int): Double {
        val c = value / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val bits = (color.value shr 32).toInt()
        return 0.2126 * channel((bits shr 16) and 0xFF) + 0.7152 * channel((bits shr 8) and 0xFF) + 0.0722 * channel(bits and 0xFF)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun surfaces(c: StudyFlowColors) = listOf("background" to c.background, "surface" to c.surface, "surfaceHigh" to c.surfaceHigh)

    /** The colors a container can sit on: itself when filled, otherwise any of the three surfaces. */
    private fun backdrops(c: StudyFlowColors, containers: List<Color>): List<Color> =
        if (containers.all { it == Color.Transparent }) surfaces(c).map { it.second } else containers

    private fun assertAtLeast(minimum: Double, label: String, fg: Color, bg: Color) {
        val value = ratio(fg, bg)
        assertTrue("$label: %.2f < $minimum".format(value), value >= minimum)
    }

    @Test
    fun everyEnabledButtonVariantHasReadableTextAndVisibleBorderInBothThemes() {
        for ((theme, c) in themes) for (variant in ButtonVariant.entries) {
            val spec = c.buttonSpec(variant, enabled = true)
            backdrops(c, spec.containerColors).forEach { bg ->
                assertAtLeast(4.5, "$theme $variant label", spec.contentColor, bg)
            }
            spec.borderColor?.let { border ->
                surfaces(c).forEach { (name, bg) -> assertAtLeast(3.0, "$theme $variant border on $name", border, bg) }
            }
        }
    }

    @Test
    fun buttonVariantsLookDifferentFromEachOther() {
        for ((_, c) in themes) {
            val specs = ButtonVariant.entries.map { c.buttonSpec(it, enabled = true) }
            assertEquals(ButtonVariant.entries.size, specs.distinct().size)
            assertEquals("Primary is the only gradient", 1, specs.count { it.containerColors.size == 2 })
        }
    }

    @Test
    fun disabledButtonsAreFlatAndDifferFromEnabledOnes() {
        for ((_, c) in themes) for (variant in ButtonVariant.entries) {
            val enabled = c.buttonSpec(variant, enabled = true)
            val disabled = c.buttonSpec(variant, enabled = false)
            assertEquals("disabled $variant must not use a gradient", 1, disabled.containerColors.size)
            assertNotEquals(enabled.contentColor, disabled.contentColor)
            assertEquals(c.textTertiary, disabled.contentColor)
        }
    }

    @Test
    fun chipsAreReadableAndSelectedIsMarkedBeyondColor() {
        for ((theme, c) in themes) {
            val normal = c.chipSpec(selected = false, enabled = true)
            val selected = c.chipSpec(selected = true, enabled = true)
            for ((label, spec) in listOf("normal" to normal, "selected" to selected)) {
                backdrops(c, listOf(spec.container)).forEach { bg -> assertAtLeast(4.5, "$theme $label chip text", spec.content, bg) }
                surfaces(c).forEach { (name, bg) -> assertAtLeast(3.0, "$theme $label chip border on $name", spec.border, bg) }
            }
            assertNotEquals("selected chip needs a different border", normal.border, selected.border)
            assertNotEquals("selected chip needs a different fill", normal.container, selected.container)
        }
    }

    @Test
    fun textFieldStatesAreVisibleAndErrorIsNotColorOnly() {
        for ((theme, c) in themes) {
            val idle = c.fieldSpec(focused = false, error = false, enabled = true)
            val focused = c.fieldSpec(focused = true, error = false, enabled = true)
            val error = c.fieldSpec(focused = true, error = true, enabled = true)
            for ((label, spec) in listOf("idle" to idle, "focused" to focused, "error" to error)) {
                surfaces(c).forEach { (name, bg) ->
                    assertAtLeast(3.0, "$theme $label border on $name", spec.border, bg)
                    assertAtLeast(4.5, "$theme $label text on $name", spec.text, bg)
                    assertAtLeast(4.5, "$theme $label placeholder on $name", spec.placeholder, bg)
                    assertAtLeast(4.5, "$theme $label label on $name", spec.label, bg)
                    assertAtLeast(4.5, "$theme $label supporting text on $name", spec.supporting, bg)
                }
            }
            assertEquals(c.focusRing, focused.border)
            assertEquals("error wins over focus", c.error, error.border)
            assertEquals(c.error, error.supporting)
            assertTrue("focus ring must be thicker than the idle outline", focused.borderWidth > idle.borderWidth)
            assertTrue("error outline must be thicker than the idle outline", error.borderWidth > idle.borderWidth)
        }
    }

    @Test
    fun disabledFieldIsClearlyInactive() {
        for ((_, c) in themes) {
            val disabled = c.fieldSpec(focused = true, error = true, enabled = false)
            assertEquals(c.divider, disabled.border)
            assertEquals(c.textTertiary, disabled.text)
        }
    }

    @Test
    fun progressBarFillIsVisibleAgainstItsTrack() {
        for ((theme, c) in themes) assertAtLeast(3.0, "$theme primary fill on track", c.primary, c.surfaceHigh)
    }

    @Test
    fun progressIsClampedAndNaNCountsAsZero() {
        assertEquals(0f, progressFraction(-1f), 0f)
        assertEquals(0f, progressFraction(Float.NaN), 0f)
        assertEquals(1f, progressFraction(7f), 0f)
        assertEquals(1f, progressFraction(Float.POSITIVE_INFINITY), 0f)
        assertEquals(0.5f, progressFraction(0.5f), 0f)
        assertEquals(0f, progressFraction(Float.NEGATIVE_INFINITY), 0f)
    }

    @Test
    fun progressPercentRoundsDownSoOneHundredMeansComplete() {
        mapOf(0f to 0, 0.07f to 7, 0.29f to 29, 0.5f to 50, 0.999f to 99, 0.9999f to 99, 1f to 100, 2f to 100, -3f to 0, Float.NaN to 0)
            .forEach { (input, expected) -> assertEquals("input $input", expected, progressPercent(input)) }
    }

    @Test
    fun progressPercentAlwaysUsesWesternDigits() {
        for (i in 0..100) assertTrue(Regex("[0-9]{1,3}").matches(progressPercent(i / 100f).toString()))
    }

    @Test
    fun touchTargetsMeetTheAndroidMinimum() {
        assertEquals(48f, ComponentSizes.MinTouchTarget.value, 0f)
        assertTrue(ComponentSizes.TextFieldMinHeight.value >= ComponentSizes.MinTouchTarget.value)
        assertTrue("focus ring must be visibly thicker than a hairline", ComponentSizes.FocusRingWidth.value >= 2f)
    }
}
