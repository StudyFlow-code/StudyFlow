package com.studyflow.app.ui.theme

import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyFlowTokensTest {

    @Test
    fun spacingIsOnTheFourDpGridAndStrictlyIncreasing() {
        val s = StudyFlowSpacing()
        val steps: List<Dp> = listOf(s.xxs, s.xs, s.sm, s.md, s.lg, s.xl, s.xxl, s.xxxl)

        steps.forEach { assertEquals("$it is off the 4 dp grid", 0f, it.value % 4f, 0f) }
        assertTrue(steps.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun motionDurationsHaveTheApprovedValuesInOrder() {
        val m = StudyFlowMotion()
        val steps = listOf(m.fastMillis, m.normalMillis, m.emphasizedMillis, m.ambientMillis)

        assertEquals(listOf(90, 160, 240, 360), steps)
        assertTrue(steps.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun enterEasingStartsQuicklyAndExitEasingStartsGently() {
        val m = StudyFlowMotion()
        for (easing in listOf(m.enterEasing, m.exitEasing)) {
            val samples = (0..20).map { easing.transform(it / 20f) }
            assertEquals(0f, samples.first(), 0.001f)
            assertEquals(1f, samples.last(), 0.001f)
            assertTrue("no overshoot or bounce", samples.zipWithNext().all { (a, b) -> b >= a - 0.001f })
            assertTrue(samples.all { it in -0.001f..1.001f })
        }
        assertTrue("enter is ahead of linear at half time", m.enterEasing.transform(0.5f) > 0.5f)
        assertTrue("exit is behind linear at half time", m.exitEasing.transform(0.5f) < 0.5f)
    }

    @Test
    fun thePressedSizeIsSubtle() {
        assertEquals(0.98f, StudyFlowMotion().pressedScale, 0f)
    }

    @Test
    fun darkDepthUsesNoShadowsAndLightUsesTwoLevels() {
        assertEquals(Dp(0f), DarkStudyFlowElevation.card)
        assertEquals(Dp(0f), DarkStudyFlowElevation.raised)
        assertTrue(LightStudyFlowElevation.card < LightStudyFlowElevation.raised)
    }

    @Test
    fun materialMappingKeepsOurSurfacesAndTextRoles() {
        val scheme = DarkStudyFlowColors.toMaterialColorScheme()

        assertEquals(DarkStudyFlowColors.background, scheme.background)
        assertEquals(DarkStudyFlowColors.surface, scheme.surface)
        assertEquals(DarkStudyFlowColors.textPrimary, scheme.onSurface)
        assertEquals(DarkStudyFlowColors.primary, scheme.primary)
    }
}
