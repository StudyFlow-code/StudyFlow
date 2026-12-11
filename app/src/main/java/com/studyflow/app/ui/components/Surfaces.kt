package com.studyflow.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The standard surface for grouped content, drawn as a designed surface rather than a flat box.
 *
 * Dark theme: a soft tonal gradient from the raised to the base surface, a faint light in the top start corner,
 * and a hairline that is brighter at the top and fades down; no shadow. Light theme: a clean white surface that
 * barely lifts (a 1 dp shadow at most). Pass [onClick] to make the whole card tappable (ripple, focus ring, button
 * semantics, at least 48 dp tall, drawn slightly smaller while pressed). The height follows the content, so nothing clips when text is long or the
 * font size grows.
 *
 * Three levels, on purpose: [StudyFlowHeroCard] for the one thing to see first, this card for grouped content,
 * and [quiet] = true for secondary content (a flat surface with a hairline: no light, no shadow, no gradient).
 */
@Composable
fun StudyFlowCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(StudyFlowTheme.spacing.md),
    quiet: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = StudyFlowTheme.colors
    val spec = remember(colors, quiet) { if (quiet) colors.quietCardSpec() else colors.cardSpec() }
    SurfaceColumn(
        modifier = modifier,
        onClick = onClick,
        contentPadding = contentPadding,
        fillColors = spec.fillColors,
        fromEnd = false,
        borderColors = spec.borderColors,
        elevation = if (quiet) ComponentSizes.NoInset else StudyFlowTheme.elevation.card.coerceAtMost(ComponentSizes.CardShadowMax),
        sheen = spec.sheen,
        waveColor = null,
        content = content,
    )
}

/**
 * The featured card: use it once per screen for the thing the student should see first (today's plan, the next
 * session). The surface carries some brand color from its top end corner, a brand-colored hairline and a few
 * faint wave lines, and it has more room inside than a normal card. Keep its text to the primary and secondary
 * text colors (a unit test checks them on the fill and under the waves). It follows the same rules as
 * [StudyFlowCard] for taps, focus and height.
 */
@Composable
fun StudyFlowHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(StudyFlowTheme.spacing.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = StudyFlowTheme.colors
    val spec = remember(colors) { colors.heroSpec() }
    SurfaceColumn(
        modifier = modifier,
        onClick = onClick,
        contentPadding = contentPadding,
        fillColors = spec.fillColors,
        fromEnd = true,
        borderColors = spec.borderColors,
        elevation = StudyFlowTheme.elevation.raised.coerceAtMost(ComponentSizes.HeroShadowMax),
        sheen = Color.Transparent,
        waveColor = spec.waveColor,
        content = content,
    )
}

/**
 * The shared body of the card family: clipped shape, then one cached drawing pass (gradient fill, optional corner
 * light, optional wave lines; the brushes and paths are rebuilt only when the size or colors change), then the
 * hairline or focus ring, then taps.
 */
@Composable
private fun SurfaceColumn(
    modifier: Modifier,
    onClick: (() -> Unit)?,
    contentPadding: PaddingValues,
    fillColors: List<Color>,
    fromEnd: Boolean,
    borderColors: List<Color>,
    elevation: Dp,
    sheen: Color,
    waveColor: Color?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = StudyFlowTheme.colors
    val shape = StudyFlowTheme.shapes.card
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hairline = StudyFlowTheme.elevation.hairline
    val hairlineBrush = remember(borderColors) { Brush.verticalGradient(borderColors) }
    val edge: Modifier = if (focused) {
        Modifier.border(ComponentSizes.FocusRingWidth, colors.focusRing, shape)
    } else {
        Modifier.border(hairline, hairlineBrush, shape)
    }

    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interactionSource) else Modifier)
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .drawWithCache {
                val rtl = layoutDirection == LayoutDirection.Rtl
                val beginsAtRight = fromEnd != rtl
                val fill: Brush = if (fillColors.size == 1) {
                    SolidColor(fillColors.first())
                } else {
                    Brush.linearGradient(
                        colors = fillColors,
                        start = Offset(if (beginsAtRight) size.width else 0f, 0f),
                        end = Offset(if (beginsAtRight) 0f else size.width, size.height),
                    )
                }
                val light: Brush? = if (sheen == Color.Transparent) null else Brush.radialGradient(
                    colors = listOf(sheen, Color.Transparent),
                    center = Offset(if (rtl) size.width else 0f, 0f),
                    radius = size.maxDimension * SHEEN_REACH,
                )
                val paths = if (waveColor == null) emptyList() else wavePaths(size.width, size.height)
                val waves = if (waveColor == null) null else waveBrush(waveColor, size.width)
                val stroke = Stroke(width = ComponentSizes.WaveStroke.toPx())
                onDrawBehind {
                    drawRect(fill)
                    if (light != null) drawRect(light)
                    if (waves != null) {
                        withTransform({ if (rtl) scale(-1f, 1f, pivot = Offset(size.width / 2f, 0f)) }) {
                            paths.forEach { drawPath(it, waves, style = stroke) }
                        }
                    }
                }
            }
            .then(edge)
            .then(
                if (onClick != null) {
                    Modifier
                        .defaultMinSize(minHeight = ComponentSizes.MinTouchTarget)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * A rounded square with a soft gradient of [tint] and a fine outline behind an icon, used to give a card, a row
 * or an empty state a visual anchor. Put an icon (for example a [StudyFlowIcon] in [tint]) in [content].
 * Use [large] for empty states and feature rows. Its corners are rounder than a button's but not a circle.
 */
@Composable
fun StudyFlowIconTile(
    modifier: Modifier = Modifier,
    tint: Color = StudyFlowTheme.colors.primary,
    large: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = StudyFlowTheme.colors
    val spec = remember(colors, tint) { colors.tileSpec(tint) }
    val shape = if (large) ComponentShapes.TileLarge else ComponentShapes.Tile
    Box(
        modifier = modifier
            .size(if (large) ComponentSizes.IconTileLarge else ComponentSizes.IconTile)
            .clip(shape)
            .background(Brush.verticalGradient(spec.fillColors), shape)
            .border(StudyFlowTheme.elevation.hairline, Brush.verticalGradient(spec.borderColors), shape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A one-pixel line in the divider color. Decorative: it is invisible to screen readers. */
@Composable
fun StudyFlowDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = ComponentSizes.NoInset,
) {
    Box(
        modifier = modifier
            .padding(start = startInset)
            .fillMaxWidth()
            .height(StudyFlowTheme.elevation.hairline)
            .background(StudyFlowTheme.colors.divider),
    )
}

/**
 * The heading that starts a section: a small gradient accent bar, the [title] (announced as a heading by screen
 * readers), an optional quieter [subtitle], and an optional [action] at the end (for example a text button).
 * The bar sits at the start, so it is on the right in Arabic. A long title wraps instead of pushing the action away.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val spacing = StudyFlowTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(ComponentSizes.AccentBarWidth)
                .fillMaxHeight()
                .clip(StudyFlowTheme.shapes.pill)
                .background(Brush.verticalGradient(StudyFlowTheme.colors.progressColors())),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = StudyFlowTheme.typography.sectionHeading,
                color = StudyFlowTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = StudyFlowTheme.typography.bodySecondary,
                    color = StudyFlowTheme.colors.textSecondary,
                )
            }
        }
        action?.invoke()
    }
}

private const val SHEEN_REACH = 0.9f
