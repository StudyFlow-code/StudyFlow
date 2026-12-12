package com.studyflow.app.ui.components

import com.studyflow.app.ui.theme.MotionPolicy
import com.studyflow.app.ui.theme.StudyFlowMotion
import org.junit.Assert.assertEquals
import org.junit.Test

class PressScaleTest {

    private val motion = StudyFlowMotion()

    private fun scale(pressed: Boolean, reducedMotion: Boolean = false, batterySaver: Boolean = false) =
        pressScaleTarget(pressed, MotionPolicy(reducedMotion, batterySaver), motion)

    @Test
    fun aPressedElementShrinksSlightly() {
        assertEquals(0.98f, scale(pressed = true), 0f)
        assertEquals(1f, scale(pressed = false), 0f)
    }

    @Test
    fun batterySaverKeepsThePressFeedback() {
        assertEquals(0.98f, scale(pressed = true, batterySaver = true), 0f)
    }

    @Test
    fun reducedMotionNeverChangesTheSize() {
        assertEquals(1f, scale(pressed = true, reducedMotion = true), 0f)
        assertEquals(1f, scale(pressed = true, reducedMotion = true, batterySaver = true), 0f)
    }
}
