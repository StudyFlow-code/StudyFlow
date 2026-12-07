package com.studyflow.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The StudyFlow button. One component, four [ButtonVariant]s.
 *
 * - The button grows with its [text] (it wraps to several lines for long French or Arabic words) and is
 *   never shorter than the 48 dp touch target. Give it `Modifier.fillMaxWidth()` for a full-width button.
 * - While [loading] it keeps its width, shows a small spinner and ignores taps. Pass [loadingDescription]
 *   (already translated) so screen readers announce the state.
 * - When [enabled] is false it looks inactive and TalkBack reads it as disabled.
 * - A visible focus ring appears for keyboard and switch-access focus.
 * - [leadingContent] is an optional icon, placed at the start (the right side in Arabic).
 *
 * The component has no text of its own, so every label comes translated from the caller.
 */
@Composable
fun StudyFlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingDescription: String? = null,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = StudyFlowTheme.colors
    val spacing = StudyFlowTheme.spacing
    val shape = StudyFlowTheme.shapes.control
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val spec = colors.buttonSpec(variant, enabled)
    val fill = remember(spec.containerColors) {
        if (spec.containerColors.size == 1) SolidColor(spec.containerColors.first())
        else Brush.horizontalGradient(spec.containerColors)
    }
    val borderColor = if (focused) colors.focusRing else spec.borderColor
    val borderWidth = if (focused) ComponentSizes.FocusRingWidth else StudyFlowTheme.elevation.hairline

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = ComponentSizes.MinTouchTarget, minHeight = ComponentSizes.MinTouchTarget)
            .clip(shape)
            .background(brush = fill, shape = shape)
            .then(if (borderColor != null) Modifier.border(borderWidth, borderColor, shape) else Modifier)
            .semantics { if (loading && loadingDescription != null) stateDescription = loadingDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = spacing.lg, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = spec.contentColor,
                strokeWidth = 2.dp,
            )
        } else {
            leadingContent?.invoke(this)
        }
        Text(
            text = text,
            style = StudyFlowTheme.typography.button,
            color = spec.contentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}
