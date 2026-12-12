package com.studyflow.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.ui.theme.LocalMotionPolicy
import com.studyflow.app.ui.theme.MotionKind
import com.studyflow.app.ui.theme.StudyFlowTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A horizontal progress bar with rounded ends. [progress] is clamped to 0..1 (see [progressFraction]).
 *
 * By default the fill is the brand gradient with a small bright dot at its leading edge; pass [color] (for
 * example a subject color) for a solid fill. The bar fills from the start of the layout, so it fills from the
 * right in Arabic. (The rule that time runs left to right in every language is for charts; a progress bar is
 * not a time axis.) The unfilled track is deliberately quiet, so always show the value as text too (the
 * progress card does). [description] names what the bar measures for screen readers.
 *
 * A new value is reported to screen readers at once; the fill then travels to it (see docs/motion.md).
 */
@Composable
fun StudyFlowProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color? = null,
    trackColor: Color = StudyFlowTheme.colors.surfaceHigh,
    description: String? = null,
) {
    val fraction = progressFraction(progress)
    val percent = progressPercent(progress)
    val colors = StudyFlowTheme.colors
    val pill = StudyFlowTheme.shapes.pill
    val fill = if (color != null) Brush.horizontalGradient(listOf(color, color))
    else Brush.horizontalGradient(colors.progressColors())
    val head = colors.onGradientButton.copy(alpha = ComponentAlphas.ProgressHead)
    val drawn = motionFloat(fraction, MotionKind.Transition, StudyFlowTheme.motion.emphasizedMillis)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ComponentSizes.ProgressBarHeight)
            .clip(pill)
            .background(trackColor)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                stateDescription = "$percent%"
                if (description != null) contentDescription = description
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .widthFraction { drawn.value }
                .clip(pill)
                .background(fill)
                .drawBehind { drawBarHead(head) },
        )
    }
}

/** Like `fillMaxWidth(fraction)`, but reads the value during layout, so a moving fill does not recompose. */
private fun Modifier.widthFraction(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) {
        (constraints.maxWidth * fraction()).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
    } else {
        constraints.minWidth
    }
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** The small bright dot at the leading edge of a progress fill. Skipped while the fill is too short to hold it. */
private fun DrawScope.drawBarHead(color: Color) {
    if (size.width < size.height * HEAD_MIN_LENGTH) return
    val edge = size.height / 2f
    val x = if (layoutDirection == LayoutDirection.Rtl) edge else size.width - edge
    drawCircle(color = color, radius = size.height * BAR_HEAD_RADIUS, center = Offset(x, size.height / 2f))
}

/**
 * A circular progress ring with the value in the middle (the percentage by default; pass [centerContent] to
 * replace it). The brand gradient fills clockwise from the top in every language, like a clock, with a faint
 * halo and a small bright dot at the leading end. [description] names what it measures; screen readers get one
 * element ("description, 65%") and skip the ring's inner content. The percentage uses Western digits and always
 * reads left to right, also inside Arabic text. The number and screen readers show a new value at once; the arc
 * then travels to it.
 */
@Composable
fun StudyFlowProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = ComponentSizes.RingSize,
    description: String? = null,
    centerContent: (@Composable () -> Unit)? = null,
) {
    val fraction = progressFraction(progress)
    val percent = progressPercent(progress)
    val colors = StudyFlowTheme.colors
    val ringColors = colors.progressColors()
    val haloColors = ringColors.map { it.copy(alpha = ComponentAlphas.RingHalo) }
    val track = colors.surfaceHigh
    val head = colors.onGradientButton.copy(alpha = ComponentAlphas.ProgressHead)
    val drawn = motionFloat(fraction, MotionKind.Transition, StudyFlowTheme.motion.emphasizedMillis)
    Box(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                stateDescription = "$percent%"
                if (description != null) contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = ComponentSizes.RingStroke.toPx()
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = FULL_CIRCLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            val arc = drawn.value
            if (arc > 0f) {
                // Rotate so the sweep starts at 12 o'clock; the gradient ends exactly where the arc ends.
                rotate(degrees = -QUARTER_TURN) {
                    drawArc(
                        brush = Brush.sweepGradient(0f to haloColors.first(), arc to haloColors.last(), 1f to haloColors.last()),
                        startAngle = 0f,
                        sweepAngle = FULL_CIRCLE * arc,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke * RING_HALO_WIDTH, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(0f to ringColors.first(), arc to ringColors.last(), 1f to ringColors.last()),
                        startAngle = 0f,
                        sweepAngle = FULL_CIRCLE * arc,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                val radius = arcSize.width / 2f
                val angle = Math.toRadians((FULL_CIRCLE * arc - QUARTER_TURN).toDouble())
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                drawCircle(
                    color = head,
                    radius = stroke * RING_HEAD_RADIUS,
                    center = Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat()),
                )
            }
        }
        if (centerContent != null) {
            centerContent()
        } else {
            // The ring has a fixed size, so its own number stops growing at 1.3x text size; the percentage is
            // still announced in full by screen readers and should also appear as normal text near the ring.
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(ComponentSizes.RingTextMaxFontScale)),
            ) {
                Text(
                    text = "$percent%",
                    style = StudyFlowTheme.typography.numberMedium.copy(textDirection = TextDirection.Ltr),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = ComponentSizes.RingStroke * 1.5f),
                )
            }
        }
    }
}

/**
 * A card with an optional [icon] tile, a title, the percentage as a number, a bar and an optional line of detail
 * (for example "3 of 8 chapters"). Pass [accentColor] (a subject color) to color the tile and the bar. When
 * [onClick] is set, a forward chevron shows that the card opens something.
 * The percentage uses Western digits 0-9 and reads left to right in every language.
 */
@Composable
fun StudyFlowProgressCard(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    accentColor: Color? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val spacing = StudyFlowTheme.spacing
    val colors = StudyFlowTheme.colors
    val typography = StudyFlowTheme.typography
    StudyFlowCard(
        modifier = modifier.semantics(mergeDescendants = true) {},
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) StudyFlowIconTile(tint = accentColor ?: colors.primary) { icon() }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = typography.sectionHeading, color = colors.textPrimary)
                if (supportingText != null) {
                    Text(text = supportingText, style = typography.bodySecondary, color = colors.textSecondary)
                }
            }
            Text(
                text = "${progressPercent(progress)}%",
                style = typography.numberMedium.copy(textDirection = TextDirection.Ltr),
                color = colors.textPrimary,
            )
            if (onClick != null) StudyFlowIcon(StudyFlowGlyph.Chevron, tint = colors.textSecondary)
        }
        Spacer(Modifier.height(spacing.sm))
        // The card's own text already says the title and the percentage, so the bar adds nothing for screen readers.
        Box(modifier = Modifier.clearAndSetSemantics {}) {
            StudyFlowProgressBar(progress = progress, color = accentColor)
        }
    }
}

/**
 * The loading indicator: three dots that pulse one after another. [description] is the already-translated text
 * screen readers announce; pass [label] (translated) to show the same words under the dots. With reduced motion
 * or Battery Saver on, the dots stay still (fading from the first to the last) instead of pulsing.
 */
@Composable
fun StudyFlowLoadingIndicator(
    description: String,
    modifier: Modifier = Modifier,
    color: Color = StudyFlowTheme.colors.primary,
    label: String? = null,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm),
    ) {
        LoadingDots(color = color, dot = ComponentSizes.LoadingDot)
        if (label != null) {
            Text(
                text = label,
                style = StudyFlowTheme.typography.bodySecondary,
                color = StudyFlowTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Three dots, shared by the loading indicator and the loading button. Decorative: callers describe the state.
 * They pulse one after another unless the motion policy forbids loops: then they are drawn still and no
 * animation clock is created at all.
 */
@Composable
internal fun LoadingDots(color: Color, dot: Dp, modifier: Modifier = Modifier) {
    if (!LocalMotionPolicy.current.allows(MotionKind.Loop)) {
        DotsRow(color, dot, modifier) { index -> rememberUpdatedState(1f - index * ComponentMotion.DotStaticStep) }
    } else {
        val transition = rememberInfiniteTransition(label = "loading-dots")
        DotsRow(color, dot, modifier) { index ->
            transition.animateFloat(
                initialValue = ComponentMotion.DotRestingAlpha,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(ComponentMotion.DotPulseMillis, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * ComponentMotion.DotStaggerMillis),
                ),
                label = "dot",
            )
        }
    }
}

/** The row of dots; [alphaOf] gives each dot's opacity as state, read only while drawing (no recomposition per frame). */
@Composable
private fun DotsRow(color: Color, dot: Dp, modifier: Modifier, alphaOf: @Composable (Int) -> State<Float>) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ComponentSizes.LoadingDotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(DOT_COUNT) { index ->
            val dotAlpha = alphaOf(index)
            Box(
                modifier = Modifier
                    .size(dot)
                    .graphicsLayer { this.alpha = dotAlpha.value }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

private const val FULL_CIRCLE = 360f
private const val QUARTER_TURN = 90f
private const val DOT_COUNT = 3
private const val HEAD_MIN_LENGTH = 2f
private const val BAR_HEAD_RADIUS = 0.18f
private const val RING_HALO_WIDTH = 1.6f
private const val RING_HEAD_RADIUS = 0.2f
