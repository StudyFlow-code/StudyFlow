package com.studyflow.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Semantic color tokens. Screens and components use these roles, never raw hex values.
 * The same tokens apply to every user, with no per-user-group styling.
 *
 * Every text/background and control/background pair below is checked against WCAG 2.x AA in
 * `StudyFlowColorsContrastTest`. Gradients are decoration only and never sit behind text,
 * except the button gradient, whose white label is tested.
 */
@Immutable
data class StudyFlowColors(
    val isDark: Boolean,
    // Surfaces
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    // Lines
    /** Decorative hairlines only. Not for controls (too faint to meet 3:1). */
    val divider: Color,
    /** Borders of inputs and controls. */
    val outline: Color,
    // Text
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    // Brand
    /** Links, icons, selected states. Also readable as text on all surfaces. */
    val primary: Color,
    val accent: Color,
    val focusRing: Color,
    // Status (always paired with an icon and a label, never color alone)
    val success: Color,
    val warning: Color,
    val error: Color,
    // Gradients
    val brandGradientStart: Color,
    val brandGradientEnd: Color,
    /** Filled-button gradient. [onGradientButton] text measures at least 5.2:1 on both ends. */
    val buttonGradientStart: Color,
    val buttonGradientEnd: Color,
    val onGradientButton: Color,
)

/** Fixed order, never cycled. Shown with a name or icon, never by color alone (some fall under 3:1 on white). */
val SubjectColors: List<Color> = listOf(
    Color(0xFF338CED), // Math
    Color(0xFFE76624), // Physics
    Color(0xFF00A888), // Chemistry
    Color(0xFFD28E05), // SVT
    Color(0xFFE24D8B), // Philosophy
    Color(0xFF0AAC23), // French
    Color(0xFF9887EF), // Arabic
    Color(0xFFEB6263), // English
)

val DarkStudyFlowColors = StudyFlowColors(
    isDark = true,
    background = Color(0xFF080D24),
    surface = Color(0xFF0F1736),
    surfaceHigh = Color(0xFF172046),
    divider = Color(0xFF2B3770),
    outline = Color(0xFF5A6AA6),
    textPrimary = Color(0xFFEEF1FF),
    textSecondary = Color(0xFFAEB7DC),
    textTertiary = Color(0xFF8791BD),
    primary = Color(0xFF9B82FF),
    accent = Color(0xFF7FB4FF),
    focusRing = Color(0xFF62A3FF),
    success = Color(0xFF2DD4A7),
    warning = Color(0xFFFBB315),
    error = Color(0xFFFF7A85),
    brandGradientStart = Color(0xFF7C5CFF),
    brandGradientEnd = Color(0xFF3E8BFF),
    buttonGradientStart = Color(0xFF6B47F5),
    buttonGradientEnd = Color(0xFF2A66D9),
    onGradientButton = Color(0xFFFFFFFF),
)

val LightStudyFlowColors = StudyFlowColors(
    isDark = false,
    background = Color(0xFFF5F6FD),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFECEFFB),
    divider = Color(0xFFDDE1F3),
    outline = Color(0xFF7C86B4),
    textPrimary = Color(0xFF0E1535),
    textSecondary = Color(0xFF4B547F),
    textTertiary = Color(0xFF5B658F),
    primary = Color(0xFF5B3CE0),
    accent = Color(0xFF1F5FD1),
    focusRing = Color(0xFF3A55D9),
    success = Color(0xFF00794A),
    warning = Color(0xFF8A5A00),
    error = Color(0xFFC62A3A),
    brandGradientStart = Color(0xFF7C5CFF),
    brandGradientEnd = Color(0xFF3E8BFF),
    buttonGradientStart = Color(0xFF6B47F5),
    buttonGradientEnd = Color(0xFF2A66D9),
    onGradientButton = Color(0xFFFFFFFF),
)
