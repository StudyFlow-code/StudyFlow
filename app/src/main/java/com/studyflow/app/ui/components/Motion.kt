package com.studyflow.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import com.studyflow.app.ui.theme.LocalMotionPolicy
import com.studyflow.app.ui.theme.MotionKind
import com.studyflow.app.ui.theme.MotionPolicy
import com.studyflow.app.ui.theme.StudyFlowMotion
import com.studyflow.app.ui.theme.StudyFlowTheme

/*
 * Every finite animation in the components goes through the helpers in this file (a test enforces it), so the
 * motion policy cannot be forgotten. When the policy does not allow the motion, the helpers hand back the new
 * value itself, in the same frame, not an animation of zero length.
 *
 * Nothing animates when it first appears: a value starts where it is and moves only when it changes.
 */

@Composable
internal fun motionFloat(
    target: Float,
    kind: MotionKind,
    durationMillis: Int,
    easing: Easing = StudyFlowTheme.motion.enterEasing,
): State<Float> {
    val policy = LocalMotionPolicy.current
    val animated = animateFloatAsState(target, policy.spec(kind, durationMillis, easing), label = "motion-float")
    val immediate = rememberUpdatedState(target)
    return if (policy.allows(kind)) animated else immediate
}

/** A color change as [MotionKind.Feedback]. A theme switch is not animated. */
@Composable
internal fun motionColor(target: Color, easing: Easing): State<Color> {
    val policy = LocalMotionPolicy.current
    val duration = StudyFlowTheme.motion.normalMillis
    val animated = key(StudyFlowTheme.colors) {
        animateColorAsState(target, policy.spec(MotionKind.Feedback, duration, easing), label = "motion-color")
    }
    val immediate = rememberUpdatedState(target)
    return if (policy.allows(MotionKind.Feedback)) animated else immediate
}

/**
 * Transparent has no color of its own, and animating to or from it can pass through a dark in-between color.
 * This returns the same color as [hue] at zero opacity instead, so only the opacity changes.
 */
internal fun Color.withHue(hue: Color): Color = if (this == Color.Transparent) hue.copy(alpha = 0f) else this

/** A small size change (an outline width) as [MotionKind.Feedback]. */
@Composable
internal fun motionDp(target: Dp, easing: Easing): State<Dp> {
    val policy = LocalMotionPolicy.current
    val duration = StudyFlowTheme.motion.normalMillis
    val animated = animateDpAsState(target, policy.spec(MotionKind.Feedback, duration, easing), label = "motion-dp")
    val immediate = rememberUpdatedState(target)
    return if (policy.allows(MotionKind.Feedback)) animated else immediate
}

/**
 * The opacity of something that has just appeared: it fades in when [shown] turns true. Layout and screen readers
 * get the element at once; only its opacity follows. Hiding is immediate.
 */
@Composable
internal fun motionAppearAlpha(shown: Boolean): State<Float> = motionFloat(
    target = if (shown) 1f else 0f,
    kind = MotionKind.Feedback,
    durationMillis = if (shown) StudyFlowTheme.motion.normalMillis else 0,
)

/** The size a button or card should be drawn at. With reduced motion it never changes. */
internal fun pressScaleTarget(pressed: Boolean, policy: MotionPolicy, motion: StudyFlowMotion): Float =
    if (pressed && policy.allows(MotionKind.Feedback)) motion.pressedScale else 1f

/**
 * Draws the element slightly smaller while pressed. Only the drawing is scaled: layout, the touch area and
 * accessibility bounds stay the same. Put it first in the chain so that background, outline and ripple follow.
 */
@Composable
internal fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val motion = StudyFlowTheme.motion
    val pressed by interactionSource.collectIsPressedAsState()
    val target = pressScaleTarget(pressed, LocalMotionPolicy.current, motion)
    val factor = motionFloat(
        target = target,
        kind = MotionKind.Feedback,
        durationMillis = motion.fastMillis,
        easing = if (pressed) motion.enterEasing else motion.exitEasing,
    )
    return drawWithContent { scale(factor.value) { this@drawWithContent.drawContent() } }
}
