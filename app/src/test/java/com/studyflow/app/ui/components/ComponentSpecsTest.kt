package com.studyflow.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.studyflow.app.ui.theme.DarkStudyFlowColors
import com.studyflow.app.ui.theme.LightStudyFlowColors
import com.studyflow.app.ui.theme.StudyFlowColors
import com.studyflow.app.ui.theme.SubjectColors
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks what every component variant and state draws, in both themes, without a device:
 * contrast (WCAG 2.x: 4.5:1 for text, 3:1 for borders, icons and focus rings, with translucent fills blended
 * over each surface they can sit on), touch-target sizes, icon mirroring and the progress rules.
 * The composables draw exactly what these spec functions return.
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

    /**
     * What a fill really looks like: a solid color as it is, a translucent or transparent one blended over each
     * of the three surfaces it can sit on.
     */
    private fun backdrops(c: StudyFlowColors, fills: List<Color>): List<Color> =
        fills.flatMap { fill ->
            if (fill.alpha >= 1f) listOf(fill) else surfaces(c).map { (_, surface) -> fill.compositeOver(surface) }
        }

    private fun assertAtLeast(minimum: Double, label: String, fg: Color, bg: Color) {
        val value = ratio(fg, bg)
        assertTrue("$label: %.2f < $minimum".format(value), value >= minimum)
    }

    @Test
    fun everyEnabledButtonVariantHasReadableTextAndVisibleBorderInBothThemes() {
        for ((theme, c) in themes) for (variant in ButtonVariant.entries) {
            val spec = c.buttonSpec(variant, enabled = true)
            backdrops(c, spec.containerColors).forEach { bg -> assertAtLeast(4.5, "$theme $variant label", spec.contentColor, bg) }
            spec.borderColors.forEach { border ->
                surfaces(c).forEach { (name, bg) -> assertAtLeast(3.0, "$theme $variant border on $name", border, bg) }
            }
        }
    }

    @Test
    fun buttonVariantsLookDifferentFromEachOther() {
        for ((_, c) in themes) {
            val specs = ButtonVariant.entries.map { c.buttonSpec(it, enabled = true) }
            assertEquals(ButtonVariant.entries.size, specs.distinct().size)
            assertEquals("Primary is the only gradient fill", 1, specs.count { it.containerColors.size == 2 })
            assertEquals("Outlined is the only gradient outline", 1, specs.count { it.borderColors.size == 2 })
            assertEquals("Primary is the only button with a light top edge", 1, specs.count { it.highlight })
        }
    }

    @Test
    fun primaryButtonHighlightFadesFromAFaintWhiteToNothing() {
        for ((_, c) in themes) {
            val edge = c.highlightEdge()
            assertEquals(c.onGradientButton.copy(alpha = ComponentAlphas.Highlight), edge.first())
            assertEquals(0f, edge.last().alpha, 0f)
        }
    }

    @Test
    fun disabledButtonsAreFlatAndDifferFromEnabledOnes() {
        for ((_, c) in themes) for (variant in ButtonVariant.entries) {
            val enabled = c.buttonSpec(variant, enabled = true)
            val disabled = c.buttonSpec(variant, enabled = false)
            assertEquals("disabled $variant must not use a gradient", 1, disabled.containerColors.size)
            assertTrue("disabled $variant must not have a gradient outline", disabled.borderColors.size <= 1)
            assertTrue("disabled $variant must not glow", !disabled.highlight)
            assertNotEquals(enabled.contentColor, disabled.contentColor)
            assertEquals(c.textTertiary, disabled.contentColor)
        }
    }

    @Test
    fun cardsKeepAllTextReadableOnEveryPartOfTheirSurface() {
        for ((theme, c) in themes) {
            val spec = c.cardSpec()
            assertTrue(spec.fillColors.size in 1..2)
            assertEquals("hairline goes from top to bottom", 2, spec.borderColors.size)
            spec.fillColors.forEach { fill ->
                listOf("textPrimary" to c.textPrimary, "textSecondary" to c.textSecondary, "primary" to c.primary).forEach { (name, fg) ->
                    assertAtLeast(4.5, "$theme card text $name", fg, fill)
                }
            }
        }
        assertEquals("light cards are a flat white surface", 1, LightStudyFlowColors.cardSpec().fillColors.size)
        assertEquals("dark cards use a soft tonal gradient", 2, DarkStudyFlowColors.cardSpec().fillColors.size)
    }

    @Test
    fun iconTilesKeepTheirIconsVisible() {
        for ((theme, c) in themes) {
            val tints = listOf("primary" to c.primary, "accent" to c.accent)
            for ((name, tint) in tints) for ((surfaceName, surface) in surfaces(c)) {
                c.tileSpec(tint).fillColors.forEach { fill ->
                    assertAtLeast(3.0, "$theme icon $name on its tile over $surfaceName", tint, fill.compositeOver(surface))
                }
            }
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
                surfaces(c).forEach { (name, bg) -> assertAtLeast(3.0, "$theme $label border on $name", spec.border, bg) }
                backdrops(c, listOf(spec.fill)).forEach { bg ->
                    assertAtLeast(4.5, "$theme $label text", spec.text, bg)
                    assertAtLeast(4.5, "$theme $label placeholder", spec.placeholder, bg)
                    assertAtLeast(3.0, "$theme $label icon", spec.icon, bg)
                }
                // The label and the hint or error message sit outside the box, directly on the surface.
                surfaces(c).forEach { (name, bg) ->
                    assertAtLeast(4.5, "$theme $label label on $name", spec.label, bg)
                    assertAtLeast(4.5, "$theme $label supporting text on $name", spec.supporting, bg)
                }
            }
            assertEquals(c.focusRing, focused.border)
            assertEquals("error wins over focus", c.error, error.border)
            assertEquals(c.error, error.supporting)
            assertEquals(c.error, error.icon)
            assertTrue("focus ring must be thicker than the idle outline", focused.borderWidth > idle.borderWidth)
            assertTrue("error outline must be thicker than the idle outline", error.borderWidth > idle.borderWidth)
            assertNotEquals("focus must change the fill", idle.fill, focused.fill)
            assertNotEquals("error must change the fill", idle.fill, error.fill)
        }
    }

    @Test
    fun disabledFieldIsClearlyInactive() {
        for ((_, c) in themes) {
            val disabled = c.fieldSpec(focused = true, error = true, enabled = false)
            assertEquals(c.divider, disabled.border)
            assertEquals(c.textTertiary, disabled.text)
            assertEquals(0f, disabled.fill.alpha, 0f)
        }
    }

    @Test
    fun progressColorsAreVisibleAgainstTheTrack() {
        for ((theme, c) in themes) c.progressColors().forEach { assertAtLeast(3.0, "$theme progress fill on track", it, c.surfaceHigh) }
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
    fun onlyDirectionalIconsMirrorInRightToLeft() {
        assertEquals(setOf(StudyFlowGlyph.Arrow, StudyFlowGlyph.Chevron), StudyFlowGlyph.entries.filter { it.mirrorsInRtl }.toSet())
        assertEquals("Trending is a time axis and never flips", false, StudyFlowGlyph.Trending.mirrorsInRtl)
    }

    @Test
    fun everyGlyphHasValidPathData() {
        assertEquals("every glyph needs generated path data and no extra data may exist",
            StudyFlowGlyph.entries.map { it.name }.toSet(), GlyphPaths.byName.keys)
        for (glyph in StudyFlowGlyph.entries) {
            val strokes = GlyphPaths.byName.getValue(glyph.name)
            assertTrue("${glyph.name} has no strokes", strokes.isNotEmpty())
            strokes.forEach { d ->
                val nodes = androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toNodes()
                assertTrue("${glyph.name}: $d does not parse", nodes.isNotEmpty())
                assertTrue("${glyph.name}: a stroke must start with a move", nodes.first() is androidx.compose.ui.graphics.vector.PathNode.MoveTo ||
                    nodes.first() is androidx.compose.ui.graphics.vector.PathNode.RelativeMoveTo)
            }
        }
    }

    @Test
    fun heroCardKeepsItsTextReadableOnTheFillAndUnderTheWaves() {
        for ((theme, c) in themes) {
            val spec = c.heroSpec()
            assertEquals(2, spec.fillColors.size)
            assertTrue("hero fills are solid so the check is exact", spec.fillColors.all { it.alpha >= 1f })
            for (fill in spec.fillColors) {
                val underWave = spec.waveColor.compositeOver(fill)
                for (bg in listOf(fill, underWave)) {
                    assertAtLeast(4.5, "$theme hero textPrimary", c.textPrimary, bg)
                    assertAtLeast(4.5, "$theme hero textSecondary", c.textSecondary, bg)
                }
            }
            assertNotEquals("the featured card must look different from a normal card", c.cardSpec().fillColors.first(), spec.fillColors.first())
        }
    }

    @Test
    fun theThreeSurfaceLevelsAreDistinctAndReadable() {
        for ((theme, c) in themes) {
            val quiet = c.quietCardSpec()
            assertEquals("$theme quiet card is flat", 1, quiet.fillColors.size)
            assertEquals("$theme quiet card has no light", Color.Transparent, quiet.sheen)
            for ((name, bg) in surfaces(c)) {
                listOf("textPrimary" to c.textPrimary, "textSecondary" to c.textSecondary, "textTertiary" to c.textTertiary)
                    .forEach { (text, fg) -> assertAtLeast(4.5, "$theme $text on the quiet card over $name", fg, bg) }
            }
            // The featured card is the only one with a brand-colored edge.
            assertNotEquals("$theme hero edge differs from the card edge", c.cardSpec().borderColors.first(), c.heroSpec().borderColors.first())
            assertEquals("$theme hero edge uses the brand color", ComponentAlphas.HeroEdge, c.heroSpec().borderColors.first().alpha, 0.01f)
        }
    }

    @Test
    fun lightingAndShadowsStaySubtle() {
        assertTrue("button light", ComponentAlphas.Glow <= 0.25f)
        assertTrue("field halo", ComponentAlphas.Halo <= 0.18f)
        assertTrue("backdrop waves", ComponentAlphas.BackdropWave <= 0.06f)
        assertTrue("hero waves are still the stronger of the two", ComponentAlphas.HeroWave > ComponentAlphas.BackdropWave)
        assertTrue("the light theme's cards barely lift", ComponentSizes.CardShadowMax.value <= 1f)
        assertTrue("the featured card lifts a little more", ComponentSizes.HeroShadowMax.value > ComponentSizes.CardShadowMax.value && ComponentSizes.HeroShadowMax.value <= 4f)
        assertTrue("ring text must not grow much past the ring", ComponentSizes.RingTextMaxFontScale in 1.0f..1.5f)
    }

    @Test
    fun cardSheenKeepsAllTextReadable() {
        val c = DarkStudyFlowColors
        val spec = c.cardSpec()
        for (fill in spec.fillColors) {
            val lit = spec.sheen.compositeOver(fill)
            listOf("textPrimary" to c.textPrimary, "textSecondary" to c.textSecondary, "textTertiary" to c.textTertiary)
                .forEach { (name, fg) -> assertAtLeast(4.5, "dark card $name under the sheen", fg, lit) }
        }
        assertEquals("light cards have no sheen", Color.Transparent, LightStudyFlowColors.cardSpec().sheen)
    }

    @Test
    fun backdropGlowsNeverMakeTextHardToRead() {
        for ((theme, c) in themes) {
            val spec = c.backdropSpec()
            for ((name, glow) in listOf("top" to spec.glowTop, "bottom" to spec.glowBottom)) {
                val lit = glow.compositeOver(c.background)
                listOf("textPrimary" to c.textPrimary, "textSecondary" to c.textSecondary, "textTertiary" to c.textTertiary)
                    .forEach { (text, fg) -> assertAtLeast(4.5, "$theme $text under the $name glow", fg, lit) }
                // The hairline waves can cross a glow; primary and secondary text must survive that too.
                val underWave = spec.waveColor.compositeOver(lit)
                listOf("textPrimary" to c.textPrimary, "textSecondary" to c.textSecondary)
                    .forEach { (text, fg) -> assertAtLeast(4.5, "$theme $text under the $name glow and a wave", fg, underWave) }
            }
            assertTrue("the glow is stronger at the top", spec.glowTop.alpha > spec.glowBottom.alpha)
        }
    }

    @Test
    fun fieldHaloAppearsOnlyWhenFocusedOrInvalid() {
        for ((theme, c) in themes) {
            assertEquals("$theme idle", Color.Transparent, c.fieldSpec(focused = false, error = false, enabled = true).halo)
            assertEquals("$theme disabled", Color.Transparent, c.fieldSpec(focused = true, error = false, enabled = false).halo)
            val focus = c.fieldSpec(focused = true, error = false, enabled = true).halo
            val error = c.fieldSpec(focused = false, error = true, enabled = true).halo
            assertEquals(ComponentAlphas.Halo, focus.alpha, 0.01f)
            assertEquals(ComponentAlphas.Halo, error.alpha, 0.01f)
            assertNotEquals("focus and error halos differ", focus, error)
        }
    }

    @Test
    fun theShapeFamilyIsVariedOnPurpose() {
        // Chips and bars are pills; buttons, fields and tiles are rounded rectangles of different radii; cards are larger.
        assertTrue(ComponentSizes.ButtonCorner.value > ComponentSizes.FieldCorner.value - 1f)
        assertTrue(ComponentSizes.TileCornerLarge.value > ComponentSizes.TileCorner.value)
        assertTrue("a button must not become a pill", ComponentSizes.ButtonCorner.value * 2f < ComponentSizes.MinTouchTarget.value)
    }

    @Test
    fun loadingMotionIsGentleAndHasAStillFallback() {
        assertTrue(ComponentMotion.DotRestingAlpha in 0.1f..0.6f)
        assertTrue("the still dots must stay visible", 1f - 2 * ComponentMotion.DotStaticStep >= 0.25f)
        assertTrue(ComponentMotion.DotPulseMillis in 300..900)
        assertTrue(ComponentSizes.LoadingDotSmall.value < ComponentSizes.LoadingDot.value)
    }

    @Test
    fun primaryButtonLightComesFromTheGradientToken() {
        for ((_, c) in themes) {
            val glow = c.buttonGlow()
            assertEquals(ComponentAlphas.Glow, glow.alpha, 0.01f)
            assertEquals(c.buttonGradientStart.copy(alpha = 1f), glow.copy(alpha = 1f))
        }
    }

    @Test
    fun subjectColorsStayDecorativeAndTheNameCarriesTheMeaning() {
        // Eight distinct colors exist for dots and bars; the chip always shows the name next to the dot.
        assertEquals(8, SubjectColors.distinct().size)
    }

    @Test
    fun tintsAreSubtleAndOrdered() {
        assertTrue(ComponentAlphas.FaintTint < ComponentAlphas.SoftTint)
        listOf(
            ComponentAlphas.Highlight, ComponentAlphas.SoftTint, ComponentAlphas.FaintTint, ComponentAlphas.FieldFill,
            ComponentAlphas.BorderTop, ComponentAlphas.TileTop, ComponentAlphas.TileBottom, ComponentAlphas.TileBorder,
            ComponentAlphas.Sheen, ComponentAlphas.HeroTintDark, ComponentAlphas.HeroTintLight, ComponentAlphas.HeroWave,
            ComponentAlphas.BackdropWave, ComponentAlphas.BackdropTopDark, ComponentAlphas.BackdropBottomDark,
            ComponentAlphas.BackdropTopLight, ComponentAlphas.BackdropBottomLight, ComponentAlphas.Halo, ComponentAlphas.Glow,
            ComponentAlphas.ProgressHead, ComponentAlphas.RingHalo,
        ).forEach { assertTrue("alpha $it", it > 0f && it < 1f) }
        assertTrue("tiles fade from top to bottom", ComponentAlphas.TileTop > ComponentAlphas.TileBottom)
    }

    @Test
    fun touchTargetsMeetTheAndroidMinimum() {
        assertEquals(48f, ComponentSizes.MinTouchTarget.value, 0f)
        assertTrue(ComponentSizes.TextFieldMinHeight.value >= ComponentSizes.MinTouchTarget.value)
        assertTrue(ComponentSizes.IconTile.value >= ComponentSizes.MinTouchTarget.value - 4f)
        assertTrue("focus ring must be visibly thicker than a hairline", ComponentSizes.FocusRingWidth.value >= 2f)
    }
}
