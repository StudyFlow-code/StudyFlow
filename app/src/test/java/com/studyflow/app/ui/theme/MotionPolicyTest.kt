package com.studyflow.app.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeMotionSettings(var scale: Float = 1f, var saver: Boolean = false) : MotionSettingsSource {
    val watchers = mutableListOf<() -> Unit>()

    override fun animatorDurationScale() = scale

    override fun isBatterySaverOn() = saver

    override fun watch(onChanged: () -> Unit): () -> Unit {
        watchers += onChanged
        return { watchers -= onChanged }
    }

    fun change(scale: Float = this.scale, saver: Boolean = this.saver) {
        this.scale = scale
        this.saver = saver
        watchers.toList().forEach { it() }
    }
}

class MotionPolicyTest {

    private val full = MotionPolicy()
    private val reduced = MotionPolicy(reducedMotion = true)
    private val saver = MotionPolicy(batterySaver = true)
    private val both = MotionPolicy(reducedMotion = true, batterySaver = true)

    @Test
    fun onlyAScaleOfZeroCountsAsReducedMotion() {
        assertEquals(reduced, MotionPolicy.from(0f, batterySaver = false))
        for (scale in listOf(0.5f, 1f, 1.5f, 10f)) {
            assertEquals(full, MotionPolicy.from(scale, batterySaver = false))
        }
        assertEquals(saver, MotionPolicy.from(1f, batterySaver = true))
        assertEquals(both, MotionPolicy.from(0f, batterySaver = true))
    }

    @Test
    fun whatMayMoveUnderEachPolicy() {
        fun allowed(policy: MotionPolicy) = MotionKind.entries.filter(policy::allows)

        assertEquals(MotionKind.entries.toList(), allowed(full))
        assertEquals(emptyList<MotionKind>(), allowed(reduced))
        assertEquals(listOf(MotionKind.Feedback), allowed(saver))
        assertEquals(emptyList<MotionKind>(), allowed(both))
    }

    /** Runs the spec the way Compose would: from 0 to 1, sampled at a point in time. */
    private fun fromZeroToOne(spec: FiniteAnimationSpec<Float>) = TargetBasedAnimation(spec, Float.VectorConverter, 0f, 1f)

    @Test
    fun anAllowedAnimationTakesItsTokenDuration() {
        val motion = StudyFlowMotion()
        val animation = fromZeroToOne(full.spec(MotionKind.Transition, motion.emphasizedMillis, motion.enterEasing))

        assertEquals(motion.emphasizedMillis * 1_000_000L, animation.durationNanos)
        assertTrue(animation.getValueFromNanos(animation.durationNanos / 2) in 0.01f..0.99f)
        assertEquals(1f, animation.getValueFromNanos(animation.durationNanos), 0.001f)
    }

    @Test
    fun aForbiddenAnimationIsAtItsTargetFromTheStart() {
        val motion = StudyFlowMotion()
        val forbidden = listOf(
            reduced to MotionKind.Feedback,
            reduced to MotionKind.Transition,
            saver to MotionKind.Transition,
            both to MotionKind.Feedback,
        )
        for ((policy, kind) in forbidden) {
            val animation = fromZeroToOne(policy.spec(kind, motion.emphasizedMillis, motion.enterEasing))
            assertEquals("$policy $kind", 0L, animation.durationNanos)
            assertEquals("$policy $kind", 1f, animation.getValueFromNanos(0L), 0f)
        }
    }

    @Test
    fun batterySaverKeepsShortFeedback() {
        val motion = StudyFlowMotion()
        val animation = fromZeroToOne(saver.spec(MotionKind.Feedback, motion.fastMillis, motion.enterEasing))

        assertEquals(motion.fastMillis * 1_000_000L, animation.durationNanos)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun anOpenScreenFollowsEverySettingChangeAndStopsWatchingAfterwards() = runTest {
        val settings = FakeMotionSettings()
        val seen = mutableListOf<MotionPolicy>()
        val job = launch { settings.policies().toList(seen) }
        runCurrent()

        settings.change(scale = 0f)
        runCurrent()
        settings.change(saver = true)
        runCurrent()
        settings.change(scale = 1f)
        runCurrent()
        settings.change(saver = false)
        runCurrent()

        assertEquals(listOf(full, reduced, both, saver, full), seen)

        job.cancel()
        runCurrent()
        assertTrue("watchers left behind", settings.watchers.isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aChangeThatDoesNotAffectThePolicyIsNotRepeated() = runTest {
        val settings = FakeMotionSettings()
        val seen = mutableListOf<MotionPolicy>()
        val job = launch { settings.policies().toList(seen) }
        runCurrent()

        settings.change(scale = 2f)
        runCurrent()

        assertEquals(listOf(full), seen)
        job.cancel()
    }

    @Test
    fun theFirstValueMatchesTheSettingsAtThatMoment() {
        assertEquals(both, FakeMotionSettings(scale = 0f, saver = true).currentPolicy())
    }
}
