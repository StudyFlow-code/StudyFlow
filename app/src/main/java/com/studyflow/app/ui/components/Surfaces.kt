package com.studyflow.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The standard surface for grouped content.
 *
 * Dark theme: a tonal surface with a hairline border and no shadow. Light theme: the same surface with one
 * soft shadow. Pass [onClick] to make the whole card tappable (it gets a ripple, a focus ring and button
 * semantics, and is at least 48 dp tall). The height follows the content, so nothing is clipped when the
 * text is long or the user increases the font size.
 */
@Composable
fun StudyFlowCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(StudyFlowTheme.spacing.md),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = StudyFlowTheme.colors
    val shape = StudyFlowTheme.shapes.card
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val borderColor = if (focused) colors.focusRing else colors.divider
    val borderWidth = if (focused) ComponentSizes.FocusRingWidth else StudyFlowTheme.elevation.hairline

    Column(
        modifier = modifier
            .shadow(StudyFlowTheme.elevation.card, shape, clip = false)
            .clip(shape)
            .background(colors.surface)
            .border(borderWidth, borderColor, shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .defaultMinSize(minHeight = ComponentSizes.MinTouchTarget)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        content = content,
    )
}

/** A one-pixel line in the divider color. Decorative: it is invisible to screen readers. */
@Composable
fun StudyFlowDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .padding(start = startInset)
            .fillMaxWidth()
            .height(StudyFlowTheme.elevation.hairline)
            .background(StudyFlowTheme.colors.divider),
    )
}

/**
 * The heading that starts a section. Announced as a heading by screen readers. The optional [action]
 * (for example a text button) sits at the end of the row; a long title wraps instead of pushing it away.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = StudyFlowTheme.typography.sectionHeading,
            color = StudyFlowTheme.colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        action?.invoke()
    }
}
