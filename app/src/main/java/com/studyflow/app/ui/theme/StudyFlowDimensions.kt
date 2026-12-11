package com.studyflow.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing on a 4 dp grid. */
@Immutable
data class StudyFlowSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
    val xxxl: Dp = 64.dp,
)

/** Corner radii. Shapes use start/end-neutral rounded corners, so they mirror correctly in RTL. */
@Immutable
data class StudyFlowShapes(
    val extraSmall: RoundedCornerShape = RoundedCornerShape(8.dp),
    val control: RoundedCornerShape = RoundedCornerShape(12.dp),
    val card: RoundedCornerShape = RoundedCornerShape(20.dp),
    val sheet: RoundedCornerShape = RoundedCornerShape(28.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
)

/**
 * Depth. Dark theme relies on tonal surfaces and a hairline, so shadows are zero there.
 * Light theme uses two soft shadow levels.
 */
@Immutable
data class StudyFlowElevation(
    val hairline: Dp = 1.dp,
    val card: Dp,
    val raised: Dp,
)

val DarkStudyFlowElevation = StudyFlowElevation(card = 0.dp, raised = 0.dp)
val LightStudyFlowElevation = StudyFlowElevation(card = 2.dp, raised = 8.dp)

/**
 * The motion tokens: four durations, two easings and the pressed size. Whether something moves at all is decided
 * by [MotionPolicy], never by these values. See docs/motion.md.
 */
@Immutable
data class StudyFlowMotion(
    /** Small interaction feedback (press and release). */
    val fastMillis: Int = 90,
    /** Standard component transitions (selection, focus, error, loading). */
    val normalMillis: Int = 160,
    /** More noticeable state changes (progress values). */
    val emphasizedMillis: Int = 240,
    /** Slow, subtle transitions. No component uses it yet. */
    val ambientMillis: Int = 360,
    /** Something arriving or becoming active: quick start, soft landing. */
    val enterEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    /** Something leaving or becoming inactive: gentle start, quick finish. */
    val exitEasing: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f),
    /** The size of a pressed button or card, as a fraction of its resting size. */
    val pressedScale: Float = 0.98f,
)
