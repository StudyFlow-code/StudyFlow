package com.studyflow.app.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** What a piece of motion is for. It decides when the motion is switched off. */
internal enum class MotionKind {
    /** Short answer to something the person did: press, selection, focus, error, loading. Kept in Battery Saver. */
    Feedback,

    /** Longer, nonessential movement such as a progress value travelling. Off in Battery Saver. */
    Transition,

    /** Motion that repeats until something else stops it. Off in Battery Saver. */
    Loop,
}

/**
 * The one place that decides whether something may move. Components ask it; they never read phone settings.
 *
 * - [reducedMotion] (the phone's animations are off): nothing moves, state changes apply at once.
 * - [batterySaver]: only [MotionKind.Feedback] moves.
 *
 * A system animator scale other than 0 (for example 0.5x or 2x) is not handled here: Compose already
 * stretches or shortens its animations by it.
 */
@Immutable
internal data class MotionPolicy(
    val reducedMotion: Boolean = false,
    val batterySaver: Boolean = false,
) {
    fun allows(kind: MotionKind): Boolean = !reducedMotion && (kind == MotionKind.Feedback || !batterySaver)

    /** A timed animation when [kind] is allowed, otherwise a jump straight to the new value. */
    fun <T> spec(kind: MotionKind, durationMillis: Int, easing: Easing): FiniteAnimationSpec<T> =
        if (allows(kind)) tween(durationMillis = durationMillis, easing = easing) else snap()

    companion object {
        fun from(animatorDurationScale: Float, batterySaver: Boolean): MotionPolicy =
            MotionPolicy(reducedMotion = animatorDurationScale == 0f, batterySaver = batterySaver)
    }
}

/** The phone settings the policy is built from. An interface so that live updates can be tested without a phone. */
internal interface MotionSettingsSource {
    fun animatorDurationScale(): Float

    fun isBatterySaverOn(): Boolean

    /** Calls [onChanged] whenever either value may have changed. Returns the function that stops watching. */
    fun watch(onChanged: () -> Unit): () -> Unit
}

internal fun MotionSettingsSource.currentPolicy(): MotionPolicy =
    MotionPolicy.from(animatorDurationScale(), isBatterySaverOn())

/** The current policy, then a new one after every change, for as long as it is collected. */
internal fun MotionSettingsSource.policies(): Flow<MotionPolicy> = callbackFlow {
    val stopWatching = watch { trySend(currentPolicy()) }
    // Read after watching has started, so a change made in between is not lost.
    trySend(currentPolicy())
    awaitClose { stopWatching() }
}.conflate().distinctUntilChanged()

/** Provided by [StudyFlowTheme]. */
internal val LocalMotionPolicy = compositionLocalOf { MotionPolicy() }
