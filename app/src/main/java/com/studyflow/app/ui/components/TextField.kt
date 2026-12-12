package com.studyflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The StudyFlow text field. The label sits above the box (so it is never squeezed or clipped in French or
 * Arabic); the box has a soft filled surface and a 1 dp outline that becomes a 2 dp focus ring with a faint
 * brand tint. An error shows an error-colored outline, a warning icon and the [errorText] message, so it is
 * never shown by color alone, and TalkBack announces it.
 *
 * - [supportingText] is a hint under the box; [errorText] replaces it while it is not null.
 * - [leadingContent] is an optional icon inside the box. [trailingContent] replaces the built-in trailing
 *   icon (the warning on errors).
 * - Give [onClear] and [clearDescription] (already translated) to show a clear button while the field has text.
 * - The box grows with multi-line text ([singleLine] = false) and never has a fixed height.
 * - The layout mirrors in right-to-left; the text follows the writing direction of what is typed.
 *
 * Focus and error changes fade the fill, outline, halo and label; an error message fades in. The message takes its
 * room at once and screen readers get the error at once. Nothing slides or resizes over time.
 *
 * It holds no state: the caller owns [value].
 */
@Composable
fun StudyFlowTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onClear: (() -> Unit)? = null,
    clearDescription: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = StudyFlowTheme.colors
    val spacing = StudyFlowTheme.spacing
    val typography = StudyFlowTheme.typography
    val shape = ComponentShapes.Field
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hasError = errorText != null
    val spec = remember(colors, focused, hasError, enabled) { colors.fieldSpec(focused = focused, error = hasError, enabled = enabled) }
    val motion = StudyFlowTheme.motion
    val easing = if (focused || hasError) motion.enterEasing else motion.exitEasing
    val fill by motionColor(spec.fill.withHue(colors.primary), easing)
    val outline by motionColor(spec.border, easing)
    val outlineWidth by motionDp(spec.borderWidth, easing)
    val halo by motionColor(spec.halo.withHue(if (hasError) colors.error else colors.focusRing), easing)
    val labelColor by motionColor(spec.label, easing)
    val errorAlpha = motionAppearAlpha(hasError)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (errorText != null) error(errorText) },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = typography.body.copy(color = spec.text),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { innerTextField ->
            // The 48 dp clear button brings its own space, so the row gives up its end padding to keep the icon
            // aligned with the warning icon and the text above it.
            val showClear = trailingContent == null && !(errorText != null && enabled) &&
                onClear != null && enabled && !readOnly && value.isNotEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(text = label, style = typography.label, color = labelColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = ComponentSizes.TextFieldMinHeight)
                        .drawBehind { drawFieldHalo(halo) }
                        .clip(shape)
                        .background(fill)
                        .border(outlineWidth, outline, shape)
                        .padding(start = spacing.md, end = if (showClear) ComponentSizes.NoInset else spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leadingContent?.invoke()
                    Box(modifier = Modifier.weight(1f).padding(vertical = spacing.sm)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(text = placeholder, style = typography.body, color = spec.placeholder)
                        }
                        innerTextField()
                    }
                    when {
                        trailingContent != null -> trailingContent()
                        errorText != null && enabled -> StudyFlowIcon(StudyFlowGlyph.Warning, tint = spec.icon)
                        onClear != null && enabled && !readOnly && value.isNotEmpty() -> Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = ComponentSizes.MinTouchTarget, minHeight = ComponentSizes.MinTouchTarget)
                                .clickable(role = Role.Button, onClick = onClear)
                                .semantics { if (clearDescription != null) contentDescription = clearDescription },
                            contentAlignment = Alignment.Center,
                        ) { StudyFlowIcon(StudyFlowGlyph.Close, tint = spec.icon, size = ComponentSizes.IconSmall) }
                    }
                }
                val message = errorText ?: supportingText
                if (message != null) {
                    Text(
                        text = message,
                        style = typography.caption,
                        color = spec.supporting,
                        modifier = Modifier.graphicsLayer { alpha = if (hasError) errorAlpha.value else 1f },
                    )
                }
            }
        },
    )
}

/** A soft ring just outside the field's outline. Does nothing for a transparent color. */
private fun DrawScope.drawFieldHalo(color: Color) {
    if (color == Color.Transparent) return
    val halo = ComponentSizes.FieldHalo.toPx()
    val corner = ComponentSizes.FieldCorner.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-halo / 2f, -halo / 2f),
        size = Size(size.width + halo, size.height + halo),
        cornerRadius = CornerRadius(corner + halo / 2f),
        style = Stroke(width = halo),
    )
}
