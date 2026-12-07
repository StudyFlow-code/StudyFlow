package com.studyflow.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The standard surface for grouped content, drawn as a designed surface rather than a flat box.
 *
 * Dark theme: a soft tonal gradient from the raised to the base surface, with a hairline that is brighter at
 * the top and fades down, and no shadow. Light theme: a clean white surface with one soft shadow.
 * Pass [onClick] to make the whole card tappable (ripple, focus ring, button semantics, at least 48 dp tall).
 * The height follows the content, so nothing clips when text is long or the user increases the font size.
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
    val spec = colors.cardSpec()
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val fill = remember(spec.fillColors) {
        if (spec.fillColors.size == 1) SolidColor(spec.fillColors.first())
        else Brush.linearGradient(spec.fillColors)
    }
    val hairline = StudyFlowTheme.elevation.hairline
    val edge: Modifier = if (focused) {
        Modifier.border(ComponentSizes.FocusRingWidth, colors.focusRing, shape)
    } else {
        Modifier.border(hairline, Brush.verticalGradient(spec.borderColors), shape)
    }

    Column(
        modifier = modifier
            .shadow(StudyFlowTheme.elevation.card, shape, clip = false)
            .clip(shape)
            .background(brush = fill, shape = shape)
            .then(edge)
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

/**
 * A rounded square with a soft tint of [tint] behind an icon, used to give a card, a row or an empty state
 * a visual anchor. Put an icon (for example a [StudyFlowIcon] in [tint]) in [content]. Use [large] for empty states.
 */
@Composable
fun StudyFlowIconTile(
    modifier: Modifier = Modifier,
    tint: Color = StudyFlowTheme.colors.primary,
    large: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .size(if (large) ComponentSizes.IconTileLarge else ComponentSizes.IconTile)
            .clip(StudyFlowTheme.shapes.control)
            .background(StudyFlowTheme.colors.tileFill(tint)),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A one-pixel line in the divider color. Decorative: it is invisible to screen readers. */
@Composable
fun StudyFlowDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = ComponentSizes.NoInset,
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
 * The heading that starts a section: a small gradient accent bar, the [title] (announced as a heading by screen
 * readers), an optional quieter [subtitle], and an optional [action] at the end (for example a text button).
 * The bar sits at the start, so it is on the right in Arabic. A long title wraps instead of pushing the action away.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val spacing = StudyFlowTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(ComponentSizes.AccentBarWidth)
                .fillMaxHeight()
                .clip(StudyFlowTheme.shapes.pill)
                .background(Brush.verticalGradient(StudyFlowTheme.colors.progressColors())),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = StudyFlowTheme.typography.sectionHeading,
                color = StudyFlowTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = StudyFlowTheme.typography.bodySecondary,
                    color = StudyFlowTheme.colors.textSecondary,
                )
            }
        }
        action?.invoke()
    }
}
