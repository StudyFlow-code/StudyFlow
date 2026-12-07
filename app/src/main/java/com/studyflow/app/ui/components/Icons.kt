package com.studyflow.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The few icons the components need, drawn in code so the app needs no icon library.
 * [mirrorsInRtl] glyphs show a direction (forward, next) and flip in right-to-left languages;
 * the others (plus, check, close, warning) never flip.
 */
enum class StudyFlowGlyph(val mirrorsInRtl: Boolean) {
    /** Points forward: right in English and French, left in Arabic. */
    Arrow(true),

    /** A small forward chevron for rows and cards. */
    Chevron(true),
    Plus(false),
    Check(false),
    Close(false),
    Warning(false),
}

/**
 * Draws one [glyph] as a rounded line icon in [tint]. It is decorative unless [description] is given
 * (already translated), in which case screen readers announce it.
 */
@Composable
fun StudyFlowIcon(
    glyph: StudyFlowGlyph,
    modifier: Modifier = Modifier,
    tint: Color = StudyFlowTheme.colors.textPrimary,
    size: Dp = ComponentSizes.IconMedium,
    description: String? = null,
) {
    val mirror = glyph.mirrorsInRtl && LocalLayoutDirection.current == LayoutDirection.Rtl
    val semanticsModifier = if (description != null) Modifier.semantics { contentDescription = description } else Modifier
    Canvas(modifier = modifier.size(size).then(semanticsModifier)) {
        val unit = this.size.minDimension / GRID
        val width = this.size.minDimension * ComponentSizes.GlyphStrokeFraction
        fun at(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun line(from: Offset, to: Offset) = drawLine(tint, from, to, width, StrokeCap.Round)
        scale(scaleX = if (mirror) -1f else 1f, scaleY = 1f) {
            when (glyph) {
                StudyFlowGlyph.Arrow -> {
                    line(at(4f, 12f), at(19f, 12f))
                    line(at(13f, 6f), at(19f, 12f))
                    line(at(13f, 18f), at(19f, 12f))
                }
                StudyFlowGlyph.Chevron -> {
                    line(at(9f, 5f), at(16f, 12f))
                    line(at(9f, 19f), at(16f, 12f))
                }
                StudyFlowGlyph.Plus -> {
                    line(at(12f, 5f), at(12f, 19f))
                    line(at(5f, 12f), at(19f, 12f))
                }
                StudyFlowGlyph.Check -> {
                    line(at(4f, 12.5f), at(9.5f, 18f))
                    line(at(9.5f, 18f), at(20f, 6.5f))
                }
                StudyFlowGlyph.Close -> {
                    line(at(6f, 6f), at(18f, 18f))
                    line(at(18f, 6f), at(6f, 18f))
                }
                StudyFlowGlyph.Warning -> {
                    drawCircle(tint, radius = 9f * unit, center = at(12f, 12f), style = Stroke(width))
                    line(at(12f, 7.5f), at(12f, 13f))
                    line(at(12f, 16.4f), at(12f, 16.6f))
                }
            }
        }
    }
}

private const val GRID = 24f
