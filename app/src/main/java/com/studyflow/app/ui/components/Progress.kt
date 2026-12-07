package com.studyflow.app.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * A thin horizontal progress bar. [progress] is clamped to 0..1 (see [progressFraction]).
 *
 * By default the fill is the brand gradient; pass [color] (for example a subject color) for a solid fill.
 * The bar fills from the start of the layout, so it fills from the right in Arabic. (The rule that time runs
 * left to right in every language is for charts; a progress bar is not a time axis.)
 * The unfilled track is deliberately quiet, so always show the value as text too (the progress card does).
 * [description] names what the bar measures for screen readers.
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
    val pill = StudyFlowTheme.shapes.pill
    val fill = if (color != null) Brush.horizontalGradient(listOf(color, color))
    else Brush.horizontalGradient(StudyFlowTheme.colors.progressColors())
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
                .fillMaxWidth(fraction)
                .clip(pill)
                .background(fill),
        )
    }
}

/**
 * A circular progress ring with the value in the middle (the percentage by default; pass [centerContent] to
 * replace it). The brand gradient fills clockwise from the top in every language, like a clock.
 * [description] names what it measures for screen readers. The percentage uses Western digits and always
 * reads left to right, also inside Arabic text.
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
    val track = colors.surfaceHigh
    Box(
        modifier = modifier
            .size(size)
            .semantics {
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
            if (fraction > 0f) {
                // Rotate so the sweep starts at 12 o'clock; the gradient ends exactly where the arc ends.
                rotate(degrees = -QUARTER_TURN) {
                    drawArc(
                        brush = Brush.sweepGradient(0f to ringColors.first(), fraction to ringColors.last(), 1f to ringColors.last()),
                        startAngle = 0f,
                        sweepAngle = FULL_CIRCLE * fraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        if (centerContent != null) {
            centerContent()
        } else {
            Text(
                text = "$percent%",
                style = StudyFlowTheme.typography.numberMedium.copy(textDirection = TextDirection.Ltr),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A card with an optional [icon] tile, a title, the percentage as a number, a bar and an optional line of detail
 * (for example "3 of 8 chapters"). Pass [accentColor] (a subject color) to color the bar.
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
        }
        Spacer(Modifier.height(spacing.sm))
        StudyFlowProgressBar(progress = progress, color = accentColor, description = title)
    }
}

/**
 * An indeterminate spinner for loading, with a quiet track. [description] is the already-translated text
 * screen readers announce; pass [label] (translated) to show the same words under the spinner.
 * Known limit: the Material spinner keeps animating when the phone's "remove animations" setting is on.
 */
@Composable
fun StudyFlowLoadingIndicator(
    description: String,
    modifier: Modifier = Modifier,
    color: Color = StudyFlowTheme.colors.primary,
    size: Dp = ComponentSizes.LoadingDefault,
    label: String? = null,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(size),
            color = color,
            strokeWidth = ComponentSizes.SpinnerStroke,
            trackColor = StudyFlowTheme.colors.surfaceHigh,
        )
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

private const val FULL_CIRCLE = 360f
private const val QUARTER_TURN = 90f
