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
 * Motion tokens only. No animation uses them yet (motion arrives in a later Phase 1 milestone),
 * and reduced-motion handling is added together with the first real animation.
 */
@Immutable
data class StudyFlowMotion(
    val instantMillis: Int = 90,
    val quickMillis: Int = 160,
    val standardMillis: Int = 240,
    val emphasizedMillis: Int = 360,
    val enterEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
)
