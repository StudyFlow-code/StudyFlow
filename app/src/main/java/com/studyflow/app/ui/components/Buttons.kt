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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The StudyFlow button: a rounded rectangle (chips and progress bars are the pills) with four [ButtonVariant]s.
 *
 * - Primary is the brand gradient with a white label, a soft light edge on top and a faint light beneath it. Outlined has a gradient
 *   outline. Secondary is a raised surface. Text is a label only.
 * - It grows with its [text] (wrapping to several lines for long French or Arabic words) and is never
 *   shorter than the 48 dp touch target. Use `Modifier.fillMaxWidth()` for a full-width button.
 * - [leadingContent] and [trailingContent] take icons (see [StudyFlowIcon]); the trailing arrow mirrors in Arabic.
 * - While [loading] it keeps its width, shows three small pulsing dots and ignores taps; pass [loadingDescription]
 *   (already translated) so screen readers announce the state.
 * - When [enabled] is false it looks flat and inactive and TalkBack reads it as disabled.
 * - A visible focus ring appears for keyboard and switch-access focus.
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
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = StudyFlowTheme.colors
    val spacing = StudyFlowTheme.spacing
    val shape = ComponentShapes.Button
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val spec = remember(colors, variant, enabled) { colors.buttonSpec(variant, enabled) }
    val glow = remember(colors) { colors.buttonGlow() }
    val fill = remember(spec.containerColors) {
        if (spec.containerColors.size == 1) SolidColor(spec.containerColors.first())
        else Brush.horizontalGradient(spec.containerColors)
    }
    val hairline = StudyFlowTheme.elevation.hairline
    val edge: Modifier = when {
        focused -> Modifier.border(ComponentSizes.FocusRingWidth, colors.focusRing, shape)
        spec.borderColors.size == 1 -> Modifier.border(hairline, spec.borderColors.first(), shape)
        spec.borderColors.size > 1 -> Modifier.border(hairline, Brush.horizontalGradient(spec.borderColors), shape)
        spec.highlight -> Modifier.border(hairline, Brush.verticalGradient(colors.highlightEdge()), shape)
        else -> Modifier
    }

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = ComponentSizes.MinTouchTarget, minHeight = ComponentSizes.MinTouchTarget)
            .then(if (variant == ButtonVariant.Primary && enabled) Modifier.drawBehind { drawButtonGlow(glow) } else Modifier)
            .clip(shape)
            .background(brush = fill, shape = shape)
            .then(edge)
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
            LoadingDots(color = spec.contentColor, dot = ComponentSizes.LoadingDotSmall)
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
        if (!loading) trailingContent?.invoke(this)
    }
}

/** A faint light under a primary button: a few soft rounded rectangles, each a little larger and pushed down. */
private fun DrawScope.drawButtonGlow(color: Color) {
    val bleed = ComponentSizes.ButtonGlowBleed.toPx()
    val drop = ComponentSizes.ButtonGlowDrop.toPx()
    val corner = ComponentSizes.ButtonCorner.toPx()
    val layer = color.copy(alpha = color.alpha / GLOW_LAYERS)
    for (i in 1..GLOW_LAYERS) {
        val grow = bleed * i / GLOW_LAYERS
        drawRoundRect(
            color = layer,
            topLeft = Offset(-grow, drop - grow),
            size = Size(size.width + 2f * grow, size.height + 2f * grow),
            cornerRadius = CornerRadius(corner + grow),
        )
    }
}

private const val GLOW_LAYERS = 4
