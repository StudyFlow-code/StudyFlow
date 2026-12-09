package com.studyflow.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * What a list or screen shows when it has nothing yet, designed as one calm group: an optional picture, a title,
 * one sentence that says what to do next, and an optional call to action (a primary button, usually).
 *
 * The picture is either an [illustration] (use [StudyFlowEmptyIllustration] for the main empty screens) or a
 * smaller [icon] in a large tile (put a [StudyFlowIcon] in the slot) for lists and panels. If both are given the
 * illustration wins. Everything is centered and grows with its text, so long French or Arabic copy wraps
 * instead of clipping.
 */
@Composable
fun StudyFlowEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    illustration: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val spacing = StudyFlowTheme.spacing
    val colors = StudyFlowTheme.colors
    val typography = StudyFlowTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        if (illustration != null) {
            illustration()
            Spacer(Modifier.height(spacing.xs))
        } else if (icon != null) {
            StudyFlowIconTile(large = true) { icon() }
            Spacer(Modifier.height(spacing.xs))
        }
        Text(
            text = title,
            style = typography.title,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = message,
            style = typography.bodySecondary,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(spacing.xs))
            action()
        }
    }
}
