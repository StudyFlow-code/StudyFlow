package com.studyflow.app.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * A subject or category chip: a small dot in the subject color, then the subject name.
 *
 * The color is only decoration. The name is always shown, and a selected chip also gets a border and a check
 * mark, so nothing depends on color alone (some subject colors are below 3:1 on the light theme).
 *
 * With [onClick] the chip is a selectable control with a 48 dp touch area (the pill itself is smaller).
 * Without it, it is a static label. Pass the subject color from `SubjectColors`.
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
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val spec = colors.chipSpec(selected = selected, enabled = enabled)
    val borderColor = if (focused) colors.focusRing else spec.border
    val borderWidth = if (focused || selected) ComponentSizes.FocusRingWidth else StudyFlowTheme.elevation.hairline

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
                .clip(StudyFlowTheme.shapes.pill)
                .background(spec.container)
                .border(borderWidth, borderColor, StudyFlowTheme.shapes.pill)
                .padding(horizontal = spacing.sm, vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (enabled) subjectColor else colors.divider),
            )
            Text(text = label, style = StudyFlowTheme.typography.label, color = spec.content)
            if (selected) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val stroke = 2.dp.toPx()
                    drawLine(
                        spec.content,
                        Offset(size.width * 0.15f, size.height * 0.55f),
                        Offset(size.width * 0.40f, size.height * 0.80f),
                        stroke,
                        StrokeCap.Round,
                    )
                    drawLine(
                        spec.content,
                        Offset(size.width * 0.40f, size.height * 0.80f),
                        Offset(size.width * 0.85f, size.height * 0.25f),
                        stroke,
                        StrokeCap.Round,
                    )
                }
            }
        }
    }
}
