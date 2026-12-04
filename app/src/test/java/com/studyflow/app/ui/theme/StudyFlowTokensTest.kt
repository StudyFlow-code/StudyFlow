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
    fun motionDurationsIncrease() {
        val m = StudyFlowMotion()
        val steps = listOf(m.instantMillis, m.quickMillis, m.standardMillis, m.emphasizedMillis)

        assertTrue(steps.zipWithNext().all { (a, b) -> a < b })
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
