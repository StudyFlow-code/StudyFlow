package com.studyflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * A thin horizontal progress bar. [progress] is clamped to 0..1 (see [progressFraction]).
 *
 * The bar fills from the start of the layout, so it fills from the right in Arabic. (The rule that time runs
 * left to right in every language is for charts; a progress bar is not a time axis.)
 * The unfilled track is deliberately quiet, so always show the value as text too (the progress card does).
 * [description] names what the bar measures for screen readers.
 */
@Composable
fun StudyFlowProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = StudyFlowTheme.colors.primary,
    trackColor: Color = StudyFlowTheme.colors.surfaceHigh,
    description: String? = null,
) {
    val fraction = progressFraction(progress)
    val percent = progressPercent(progress)
    val pill = StudyFlowTheme.shapes.pill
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
                .background(color),
        )
    }
}

/**
 * A card with a title, the percentage as a number, a bar and an optional line of detail
 * (for example "3 of 8 chapters"). Pass [accentColor] (a subject color) to color the bar.
 * The percentage uses Western digits 0-9 in every language.
 */
@Composable
fun StudyFlowProgressCard(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    accentColor: Color = StudyFlowTheme.colors.primary,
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
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${progressPercent(progress)}%",
                style = typography.numberMedium,
                color = colors.textPrimary,
            )
        }
        Spacer(Modifier.height(spacing.sm))
        StudyFlowProgressBar(progress = progress, color = accentColor, description = title)
        if (supportingText != null) {
            Spacer(Modifier.height(spacing.xs))
            Text(text = supportingText, style = typography.bodySecondary, color = colors.textSecondary)
        }
    }
}

/**
 * An indeterminate spinner for loading. [description] is the already-translated text screen readers announce.
 * Known limit: the Material spinner keeps animating when the phone's "remove animations" setting is on.
 */
@Composable
fun StudyFlowLoadingIndicator(
    description: String,
    modifier: Modifier = Modifier,
    color: Color = StudyFlowTheme.colors.primary,
    size: Dp = 32.dp,
) {
    CircularProgressIndicator(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description },
        color = color,
        strokeWidth = 3.dp,
    )
}
