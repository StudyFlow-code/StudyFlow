package com.studyflow.app.ui.components

import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The StudyFlow text field: the label sits above the box (so it never gets squeezed or clipped in French or
 * Arabic), the box has a 1 dp outline that becomes a 2 dp focus ring, and an error shows a thicker error-colored outline and
 * the [errorText] message, so an error is never shown by color alone and is also announced by TalkBack.
 *
 * - [supportingText] is a hint under the box; [errorText] replaces it while it is not null.
 * - [leadingContent] and [trailingContent] are optional icons or small controls inside the box.
 * - The box grows with multi-line text ([singleLine] = false) and never has a fixed height.
 * - Text and cursor follow the writing direction of what is typed, and the layout mirrors in right-to-left.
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
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = StudyFlowTheme.colors
    val spacing = StudyFlowTheme.spacing
    val typography = StudyFlowTheme.typography
    val shape = StudyFlowTheme.shapes.control
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val spec = colors.fieldSpec(focused = focused, error = errorText != null, enabled = enabled)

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
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(text = label, style = typography.label, color = spec.label)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = ComponentSizes.TextFieldMinHeight)
                        .clip(shape)
                        .border(spec.borderWidth, spec.border, shape)
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leadingContent?.invoke()
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(text = placeholder, style = typography.body, color = spec.placeholder)
                        }
                        innerTextField()
                    }
                    trailingContent?.invoke()
                }
                val message = errorText ?: supportingText
                if (message != null) {
                    Text(text = message, style = typography.caption, color = spec.supporting)
                }
            }
        },
    )
}
