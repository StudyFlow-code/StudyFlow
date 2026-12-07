package com.studyflow.app.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.theme.StudyFlowColors

/**
 * The decisions behind each component, written as plain functions of the design tokens.
 *
 * They contain no Compose UI, so unit tests can check every variant and state in both themes
 * (contrast, touch size, progress rules) without a device. The composables only draw what these return.
 */
object ComponentSizes {
    /** Android's recommended minimum touch target. Everything tappable is at least this tall. */
    val MinTouchTarget: Dp = 48.dp
    val TextFieldMinHeight: Dp = 56.dp
    val FocusRingWidth: Dp = 2.dp
    val ProgressBarHeight: Dp = 8.dp
}

enum class ButtonVariant {
    /** The one main action of a screen. Brand gradient with a white label. */
    Primary,

    /** A secondary action next to a primary one. Filled with the raised surface color. */
    Secondary,

    /** A quieter action with a visible border. */
    Outlined,

    /** The lowest emphasis: no container, colored label (for example an action in a section header). */
    Text,
}

@Immutable
internal data class ButtonSpec(
    /** One color is a flat fill, two colors are a left-to-right gradient. [Color.Transparent] means no fill. */
    val containerColors: List<Color>,
    val contentColor: Color,
    val borderColor: Color?,
)

internal fun StudyFlowColors.buttonSpec(variant: ButtonVariant, enabled: Boolean): ButtonSpec {
    if (!enabled) {
        // Disabled controls are exempt from contrast rules (WCAG 1.4.3) but stay legible and clearly inactive.
        val filled = variant == ButtonVariant.Primary || variant == ButtonVariant.Secondary
        return ButtonSpec(
            containerColors = listOf(if (filled) surfaceHigh else Color.Transparent),
            contentColor = textTertiary,
            borderColor = if (variant == ButtonVariant.Outlined) divider else null,
        )
    }
    return when (variant) {
        ButtonVariant.Primary -> ButtonSpec(listOf(buttonGradientStart, buttonGradientEnd), onGradientButton, null)
        ButtonVariant.Secondary -> ButtonSpec(listOf(surfaceHigh), textPrimary, null)
        ButtonVariant.Outlined -> ButtonSpec(listOf(Color.Transparent), primary, outline)
        ButtonVariant.Text -> ButtonSpec(listOf(Color.Transparent), primary, null)
    }
}

@Immutable
internal data class ChipSpec(val container: Color, val content: Color, val border: Color)

/** A selected chip is never marked by color alone: it also gets a check mark (see SubjectChip). */
internal fun StudyFlowColors.chipSpec(selected: Boolean, enabled: Boolean): ChipSpec = when {
    !enabled -> ChipSpec(Color.Transparent, textTertiary, divider)
    selected -> ChipSpec(surfaceHigh, textPrimary, primary)
    else -> ChipSpec(Color.Transparent, textSecondary, outline)
}

@Immutable
internal data class FieldSpec(
    val border: Color,
    val borderWidth: Dp,
    val text: Color,
    val placeholder: Color,
    val label: Color,
    val supporting: Color,
)

internal fun StudyFlowColors.fieldSpec(focused: Boolean, error: Boolean, enabled: Boolean): FieldSpec = when {
    !enabled -> FieldSpec(divider, 1.dp, textTertiary, textTertiary, textTertiary, textTertiary)
    error -> FieldSpec(this.error, ComponentSizes.FocusRingWidth, textPrimary, textTertiary, textSecondary, this.error)
    focused -> FieldSpec(focusRing, ComponentSizes.FocusRingWidth, textPrimary, textTertiary, textSecondary, textSecondary)
    else -> FieldSpec(outline, 1.dp, textPrimary, textTertiary, textSecondary, textSecondary)
}

/** Progress is clamped to 0..1; a NaN (for example 0 / 0) counts as no progress. */
fun progressFraction(value: Float): Float = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)

/**
 * Whole percent, rounded down so "100" only ever means complete. Built from an Int, so it always
 * uses Western digits 0-9, also in Arabic.
 */
fun progressPercent(value: Float): Int = (progressFraction(value) * 100f + 0.001f).toInt()
