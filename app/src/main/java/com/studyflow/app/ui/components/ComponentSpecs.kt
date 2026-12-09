package com.studyflow.app.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.theme.StudyFlowColors

/**
 * The decisions behind each component, written as plain functions of the design tokens.
 *
 * They contain no Compose UI, so unit tests can check every variant and state in both themes
 * (contrast, touch size, progress rules) without a device. The composables only draw what these return.
 * Every number the composables use lives here with a name (a test forbids dp literals elsewhere).
 */
object ComponentSizes {
    /** Android's recommended minimum touch target. Everything tappable is at least this tall. */
    val MinTouchTarget: Dp = 48.dp
    val TextFieldMinHeight: Dp = 56.dp
    val FocusRingWidth: Dp = 2.dp
    val ProgressBarHeight: Dp = 10.dp

    val NoInset: Dp = 0.dp
    val IconSmall: Dp = 16.dp
    val IconMedium: Dp = 20.dp
    val IconTile: Dp = 44.dp
    val IconTileLarge: Dp = 64.dp
    val ChipDot: Dp = 10.dp
    val RingSize: Dp = 104.dp
    val RingStroke: Dp = 10.dp
    val AccentBarWidth: Dp = 4.dp

    /** Corner radii of the shapes that are not pills: buttons and fields, icon tiles. Pills are for chips and bars. */
    val ButtonCorner: Dp = 16.dp
    val FieldCorner: Dp = 14.dp
    val TileCorner: Dp = 14.dp
    val TileCornerLarge: Dp = 22.dp

    /** The soft ring around a focused or invalid field, outside its outline. */
    val FieldHalo: Dp = 3.dp

    /** Loading dots. */
    val LoadingDot: Dp = 8.dp
    val LoadingDotSmall: Dp = 6.dp
    val LoadingDotGap: Dp = 6.dp

    /** The empty-state illustration is drawn on a square of this size. */
    val IllustrationSize: Dp = 148.dp

    /** The decorative wave lines. */
    val WaveStroke: Dp = 1.5.dp

    /** How far the soft light under a primary button reaches beyond it, and how far it is pushed down. */
    val ButtonGlowBleed: Dp = 10.dp
    val ButtonGlowDrop: Dp = 5.dp

    /**
     * The most a card casts in the light theme, whatever the theme's elevation tokens say: a normal card barely
     * lifts, the featured card lifts a little more. Dark theme tokens are zero, so dark cards never cast.
     */
    val CardShadowMax: Dp = 1.dp
    val HeroShadowMax: Dp = 4.dp

    /** The ring's default center text stops growing at this font scale, because the ring itself has a fixed size. */
    const val RingTextMaxFontScale: Float = 1.3f

    /** Stroke of an icon glyph as a fraction of its size (1.8 on the 24-unit grid the icons are drawn on). */
    const val GlyphStrokeFraction: Float = 0.075f
}

/** Timing of the one looping animation (the loading dots). Everything else in the components is still. */
object ComponentMotion {
    const val DotPulseMillis: Int = 560
    const val DotStaggerMillis: Int = 160
    const val DotRestingAlpha: Float = 0.3f

    /** With "remove animations" on, the dots stay still and fade from the first to the last by this step. */
    const val DotStaticStep: Float = 0.35f
}

/** Corner shapes built from [ComponentSizes], so the shape family lives in one place. */
internal object ComponentShapes {
    val Button = RoundedCornerShape(ComponentSizes.ButtonCorner)
    val Field = RoundedCornerShape(ComponentSizes.FieldCorner)
    val Tile = RoundedCornerShape(ComponentSizes.TileCorner)
    val TileLarge = RoundedCornerShape(ComponentSizes.TileCornerLarge)
}

/** Opacity of tints and highlights. Always applied to an existing token, never to a new color. */
object ComponentAlphas {
    /** The light edge along the top of a primary button. */
    const val Highlight: Float = 0.28f
    const val SoftTint: Float = 0.14f
    const val FaintTint: Float = 0.05f
    const val FieldFill: Float = 0.5f
    /** The brighter top edge of a dark card's hairline. */
    const val BorderTop: Float = 0.6f

    /** Icon tile: tint at the top fading to a fainter tint at the bottom, and its outline. */
    const val TileTop: Float = 0.18f
    const val TileBottom: Float = 0.06f
    const val TileBorder: Float = 0.35f

    /** The soft light in the top corner of a dark card. */
    const val Sheen: Float = 0.06f

    /** How much brand color the featured card mixes into its surface. */
    const val HeroTintDark: Float = 0.38f
    const val HeroTintLight: Float = 0.14f

    /** Decorative wave lines on the featured card and (fainter) on the backdrop. */
    const val HeroWave: Float = 0.10f
    const val BackdropWave: Float = 0.05f

    /** The two soft glows of the backdrop, strongest near the top. Tuned so hint text still reads on them. */
    const val BackdropTopDark: Float = 0.22f
    const val BackdropBottomDark: Float = 0.14f
    const val BackdropTopLight: Float = 0.11f
    const val BackdropBottomLight: Float = 0.08f

    /** The ring around a focused or invalid field. */
    const val Halo: Float = 0.14f

    /** The brand-colored hairline at the top of the featured card (what sets it apart from a normal card). */
    const val HeroEdge: Float = 0.40f

    /** The soft light under a primary button. */
    const val Glow: Float = 0.20f

    /** The small bright dot at the leading edge of a progress fill, and the faint halo around the ring's arc. */
    const val ProgressHead: Float = 0.75f
    const val RingHalo: Float = 0.18f
}

enum class ButtonVariant {
    /** The one main action of a screen. Brand gradient with a white label. */
    Primary,

    /** A secondary action next to a primary one. Filled with the raised surface color. */
    Secondary,

    /** A quieter action with a gradient outline. */
    Outlined,

    /** The lowest emphasis: no container, colored label (for example a "see all" link). */
    Text,
}

@Immutable
internal data class ButtonSpec(
    /** One color is a flat fill, two colors are a left-to-right gradient. [Color.Transparent] means no fill. */
    val containerColors: List<Color>,
    val contentColor: Color,
    /** Empty = no border, one color = solid, two colors = gradient from start to end. */
    val borderColors: List<Color>,
    /** A soft light edge along the top, for depth on the filled primary button. */
    val highlight: Boolean,
)

internal fun StudyFlowColors.buttonSpec(variant: ButtonVariant, enabled: Boolean): ButtonSpec {
    if (!enabled) {
        // Disabled controls are exempt from contrast rules (WCAG 1.4.3) but stay legible and clearly inactive.
        val filled = variant == ButtonVariant.Primary || variant == ButtonVariant.Secondary
        return ButtonSpec(
            containerColors = listOf(if (filled) surfaceHigh else Color.Transparent),
            contentColor = textTertiary,
            borderColors = if (variant == ButtonVariant.Outlined) listOf(divider) else emptyList(),
            highlight = false,
        )
    }
    return when (variant) {
        ButtonVariant.Primary -> ButtonSpec(listOf(buttonGradientStart, buttonGradientEnd), onGradientButton, emptyList(), true)
        ButtonVariant.Secondary -> ButtonSpec(listOf(surfaceHigh), textPrimary, emptyList(), false)
        ButtonVariant.Outlined -> ButtonSpec(listOf(Color.Transparent), textPrimary, listOf(primary, accent), false)
        ButtonVariant.Text -> ButtonSpec(listOf(Color.Transparent), primary, emptyList(), false)
    }
}

/** The light edge on top of the primary button, fading to nothing. Built from the white label color token. */
internal fun StudyFlowColors.highlightEdge(): List<Color> =
    listOf(onGradientButton.copy(alpha = ComponentAlphas.Highlight), Color.Transparent)

@Immutable
internal data class CardSpec(
    /** One color = flat, two colors = soft diagonal tonal gradient from the top start corner. */
    val fillColors: List<Color>,
    /** Hairline from the top (brighter) to the bottom (fainter). */
    val borderColors: List<Color>,
    /** A faint light in the top start corner (dark theme only). [Color.Transparent] means none. */
    val sheen: Color,
)

internal fun StudyFlowColors.cardSpec(): CardSpec =
    if (isDark) {
        CardSpec(
            fillColors = listOf(surfaceHigh, surface),
            borderColors = listOf(outline.copy(alpha = ComponentAlphas.BorderTop), divider),
            sheen = primary.copy(alpha = ComponentAlphas.Sheen),
        )
    } else {
        CardSpec(listOf(surface), listOf(divider, divider), Color.Transparent)
    }

@Immutable
internal data class HeroSpec(
    /** Diagonal fill from the top end corner (brand tinted) to the bottom start corner (plain surface). */
    val fillColors: List<Color>,
    val waveColor: Color,
    val borderColors: List<Color>,
)

/** The featured card: the surface with some brand color mixed in, so one card per screen can stand out. */
internal fun StudyFlowColors.heroSpec(): HeroSpec {
    val base = if (isDark) surfaceHigh else surface
    val tint = if (isDark) buttonGradientStart else brandGradientStart
    val amount = if (isDark) ComponentAlphas.HeroTintDark else ComponentAlphas.HeroTintLight
    return HeroSpec(
        fillColors = listOf(tint.copy(alpha = amount).compositeOver(base), surface),
        waveColor = primary.copy(alpha = ComponentAlphas.HeroWave),
        borderColors = listOf(
            (if (isDark) primary else brandGradientStart).copy(alpha = ComponentAlphas.HeroEdge),
            divider,
        ),
    )
}

/** The quiet surface for secondary content (settings-like lists, notes): flat, hairline only, no light, no shadow. */
internal fun StudyFlowColors.quietCardSpec(): CardSpec = CardSpec(listOf(surface), listOf(divider, divider), Color.Transparent)

@Immutable
internal data class BackdropSpec(val glowTop: Color, val glowBottom: Color, val waveColor: Color)

/** The atmosphere behind a screen: two soft brand glows and faint wave lines, over the background color. */
internal fun StudyFlowColors.backdropSpec(): BackdropSpec = BackdropSpec(
    glowTop = brandGradientStart.copy(alpha = if (isDark) ComponentAlphas.BackdropTopDark else ComponentAlphas.BackdropTopLight),
    glowBottom = brandGradientEnd.copy(alpha = if (isDark) ComponentAlphas.BackdropBottomDark else ComponentAlphas.BackdropBottomLight),
    waveColor = primary.copy(alpha = ComponentAlphas.BackdropWave),
)

@Immutable
internal data class TileSpec(
    /** Top to bottom. */
    val fillColors: List<Color>,
    /** Top to bottom. */
    val borderColors: List<Color>,
)

/** The soft tinted gradient and outline behind an icon, using the tile's own color. */
internal fun StudyFlowColors.tileSpec(tint: Color): TileSpec = TileSpec(
    fillColors = listOf(tint.copy(alpha = ComponentAlphas.TileTop), tint.copy(alpha = ComponentAlphas.TileBottom)),
    borderColors = listOf(tint.copy(alpha = ComponentAlphas.TileBorder), tint.copy(alpha = ComponentAlphas.TileBottom)),
)

/** The soft light under a primary button, built from the gradient's start token. */
internal fun StudyFlowColors.buttonGlow(): Color = buttonGradientStart.copy(alpha = ComponentAlphas.Glow)

@Immutable
internal data class ChipSpec(val container: Color, val content: Color, val border: Color)

/** A selected chip is never marked by color alone: it also gets a check mark (see SubjectChip). */
internal fun StudyFlowColors.chipSpec(selected: Boolean, enabled: Boolean): ChipSpec = when {
    !enabled -> ChipSpec(Color.Transparent, textTertiary, divider)
    selected -> ChipSpec(primary.copy(alpha = ComponentAlphas.SoftTint), textPrimary, primary)
    else -> ChipSpec(Color.Transparent, textSecondary, outline)
}

@Immutable
internal data class FieldSpec(
    val fill: Color,
    val border: Color,
    val borderWidth: Dp,
    val text: Color,
    val placeholder: Color,
    val label: Color,
    val supporting: Color,
    /** Color of icons inside the box (leading icon, clear button, warning). */
    val icon: Color,
    /** A soft ring just outside the outline while focused or invalid. [Color.Transparent] means none. */
    val halo: Color,
)

internal fun StudyFlowColors.fieldSpec(focused: Boolean, error: Boolean, enabled: Boolean): FieldSpec = when {
    !enabled -> FieldSpec(Color.Transparent, divider, StudyFlowFieldWidths.Idle, textTertiary, textTertiary, textTertiary, textTertiary, textTertiary, Color.Transparent)
    error -> FieldSpec(this.error.copy(alpha = ComponentAlphas.FaintTint), this.error, ComponentSizes.FocusRingWidth, textPrimary, textTertiary, textSecondary, this.error, this.error, this.error.copy(alpha = ComponentAlphas.Halo))
    focused -> FieldSpec(primary.copy(alpha = ComponentAlphas.FaintTint), focusRing, ComponentSizes.FocusRingWidth, textPrimary, textTertiary, textSecondary, textSecondary, primary, focusRing.copy(alpha = ComponentAlphas.Halo))
    else -> FieldSpec(surfaceHigh.copy(alpha = ComponentAlphas.FieldFill), outline, StudyFlowFieldWidths.Idle, textPrimary, textTertiary, textSecondary, textSecondary, textSecondary, Color.Transparent)
}

private object StudyFlowFieldWidths {
    /** The idle outline is the design system's hairline, 1 dp. */
    val Idle: Dp = 1.dp
}

/** Colors of the progress bar and ring: the same two brand tokens as the gradient outline. */
internal fun StudyFlowColors.progressColors(): List<Color> = listOf(primary, accent)

/** Progress is clamped to 0..1; a NaN (for example 0 / 0) counts as no progress. */
fun progressFraction(value: Float): Float = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)

/**
 * Whole percent, rounded down so "100" only ever means complete. Built from an Int, so it always
 * uses Western digits 0-9, also in Arabic.
 */
fun progressPercent(value: Float): Int = (progressFraction(value) * 100f + 0.001f).toInt()
