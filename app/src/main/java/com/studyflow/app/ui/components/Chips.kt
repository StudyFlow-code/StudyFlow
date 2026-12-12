package com.studyflow.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * A subject or category chip: a small dot in the subject color, then the subject name.
 *
 * The color is only decoration. The name is always shown, and a selected chip also gets a tinted fill, a 2 dp
 * border and a check mark, so nothing depends on color alone (some subject colors are below 3:1 on the light theme).
 *
 * With [onClick] the chip is a selectable control with a 48 dp touch area (the pill itself is smaller).
 * Without it, it is a static label. Pass the subject color from `SubjectColors`.
 *
 * A selection change fades the colors, the border and the check mark. The selected state itself, and the room the
 * check mark takes, change at once.
 */
@Composable
fun SubjectChip(
    label: String,
    subjectColor: Color,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = StudyFlowTheme.colors
    val spacing = StudyFlowTheme.spacing
    val pill = StudyFlowTheme.shapes.pill
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val spec = colors.chipSpec(selected = selected, enabled = enabled)
    val motion = StudyFlowTheme.motion
    val easing = if (selected) motion.enterEasing else motion.exitEasing
    val container by motionColor(spec.container.withHue(colors.primary), easing)
    val content by motionColor(spec.content, easing)
    val restingBorder by motionColor(spec.border, easing)
    val restingWidth by motionDp(if (selected) ComponentSizes.FocusRingWidth else StudyFlowTheme.elevation.hairline, easing)
    val checkAlpha = motionAppearAlpha(selected)
    // The keyboard focus ring is never animated: it must be there as soon as focus arrives.
    val borderColor = if (focused) colors.focusRing else restingBorder
    val borderWidth = if (focused) ComponentSizes.FocusRingWidth else restingWidth

    val touchModifier = if (onClick != null) {
        Modifier
            .defaultMinSize(minHeight = ComponentSizes.MinTouchTarget)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier
    }

    Box(modifier = modifier.then(touchModifier), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .clip(pill)
                .background(container)
                .border(borderWidth, borderColor, pill)
                .padding(horizontal = spacing.sm, vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(ComponentSizes.ChipDot)
                    .clip(CircleShape)
                    .background(if (enabled) subjectColor else colors.divider),
            )
            // weight(fill = false): a long name wraps inside the chip, and the check mark is never pushed out of it.
            Text(
                text = label,
                style = StudyFlowTheme.typography.label,
                color = content,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (selected) {
                StudyFlowIcon(
                    StudyFlowGlyph.Check,
                    modifier = Modifier.graphicsLayer { alpha = checkAlpha.value },
                    tint = content,
                    size = ComponentSizes.IconSmall,
                )
            }
        }
    }
}
