package com.studyflow.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.studyflow.app.domain.model.AppLanguage
import com.studyflow.app.domain.model.ThemeMode

val LocalStudyFlowColors = staticCompositionLocalOf { DarkStudyFlowColors }
val LocalStudyFlowSpacing = staticCompositionLocalOf { StudyFlowSpacing() }
val LocalStudyFlowShapes = staticCompositionLocalOf { StudyFlowShapes() }
val LocalStudyFlowElevation = staticCompositionLocalOf { DarkStudyFlowElevation }
val LocalStudyFlowMotion = staticCompositionLocalOf { StudyFlowMotion() }
val LocalStudyFlowTypography = staticCompositionLocalOf { StudyFlowTypography.Latin }

/** Access to the design tokens: `StudyFlowTheme.colors.textSecondary`, `StudyFlowTheme.spacing.md`, ... */
object StudyFlowTheme {
    val colors: StudyFlowColors
        @Composable @ReadOnlyComposable get() = LocalStudyFlowColors.current
    val spacing: StudyFlowSpacing
        @Composable @ReadOnlyComposable get() = LocalStudyFlowSpacing.current
    val shapes: StudyFlowShapes
        @Composable @ReadOnlyComposable get() = LocalStudyFlowShapes.current
    val elevation: StudyFlowElevation
        @Composable @ReadOnlyComposable get() = LocalStudyFlowElevation.current
    val motion: StudyFlowMotion
        @Composable @ReadOnlyComposable get() = LocalStudyFlowMotion.current
    val typography: StudyFlowTypography
        @Composable @ReadOnlyComposable get() = LocalStudyFlowTypography.current
}

/**
 * The language the app is showing, read from the active configuration locale (which already includes
 * the per-app language choice). Anything unsupported counts as English.
 */
@Composable
@ReadOnlyComposable
fun currentAppLanguage(): AppLanguage {
    val tag = LocalConfiguration.current.locales[0]?.toLanguageTag().orEmpty()
    return AppLanguage.fromTag(tag) ?: AppLanguage.Fallback
}

/**
 * StudyFlow theme. Dark navy is the default. The same tokens serve every user.
 * The type scale follows [language]: Manrope for English and French, Vazirmatn for Arabic.
 */
@Composable
fun StudyFlowTheme(
    themeMode: ThemeMode = ThemeMode.Default,
    language: AppLanguage = currentAppLanguage(),
    content: @Composable () -> Unit,
) {
    val dark = themeMode.isDark(systemIsDark = isSystemInDarkTheme())
    val colors = if (dark) DarkStudyFlowColors else LightStudyFlowColors
    val elevation = if (dark) DarkStudyFlowElevation else LightStudyFlowElevation
    val typography = StudyFlowTypography.forLanguage(language)

    CompositionLocalProvider(
        LocalStudyFlowColors provides colors,
        LocalStudyFlowSpacing provides StudyFlowSpacing(),
        LocalStudyFlowShapes provides StudyFlowShapes(),
        LocalStudyFlowElevation provides elevation,
        LocalStudyFlowMotion provides StudyFlowMotion(),
        LocalMotionPolicy provides rememberSystemMotionPolicy(),
        LocalStudyFlowTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = typography.toMaterialTypography(),
            shapes = Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(20.dp),
                large = RoundedCornerShape(28.dp),
                extraLarge = RoundedCornerShape(28.dp),
            ),
        ) {
            Surface(color = colors.background, content = content)
        }
    }
}

/** Maps our semantic tokens onto Material 3 so stock Material components already look on-brand. */
internal fun StudyFlowColors.toMaterialColorScheme(): ColorScheme {
    // Text drawn on filled primary/accent/status colors: navy on the light dark-theme tints, white on the deep light-theme ones.
    val onFilled = if (isDark) background else Color.White
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onFilled,
        primaryContainer = surfaceHigh,
        onPrimaryContainer = textPrimary,
        secondary = accent,
        onSecondary = onFilled,
        secondaryContainer = surfaceHigh,
        onSecondaryContainer = textPrimary,
        tertiary = accent,
        onTertiary = onFilled,
        tertiaryContainer = surfaceHigh,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = textSecondary,
        surfaceTint = primary,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = primary,
        error = error,
        onError = onFilled,
        errorContainer = surfaceHigh,
        onErrorContainer = error,
        outline = outline,
        outlineVariant = divider,
        scrim = Color.Black,
        surfaceDim = background,
        surfaceBright = surfaceHigh,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHigh,
    )
}
