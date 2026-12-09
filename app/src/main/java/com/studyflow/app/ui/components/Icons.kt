package com.studyflow.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The icons the components need. They are the open-source Lucide line icons (ISC license, see
 * `third_party/lucide`), stored as plain path data in `GlyphPaths.kt` and drawn with Compose's own path
 * parser, so the app needs no icon library.
 *
 * [mirrorsInRtl] glyphs show a direction (forward, next) and flip in right-to-left languages. The others never
 * flip, including [Trending]: a rising line is a time axis, and time runs left to right in every language.
 */
enum class StudyFlowGlyph(val mirrorsInRtl: Boolean) {
    /** Points forward: right in English and French, left in Arabic. */
    Arrow(true),

    /** A small forward chevron for rows and cards. */
    Chevron(true),
    Add(false),
    Check(false),
    Close(false),
    Warning(false),

    /** Rising bars: progress and statistics. */
    Progress(false),

    /** A target: focus and goals. */
    Focus(false),

    /** A calendar: plans and schedules. */
    Plan(false),

    /** A bolt: achievements and energy. */
    Achieve(false),

    /** An open book: subjects and revision. */
    Book(false),
    Bell(false),
    Timer(false),

    /** A rising line: improvement over time. */
    Trending(false),

    /** A page of text: notes and tasks. */
    Document(false),
    Trophy(false),
}

/** Parsed once, on first use. Paths live on the 24-unit grid. */
private val parsedGlyphs: Map<StudyFlowGlyph, List<Path>> by lazy {
    StudyFlowGlyph.entries.associateWith { glyph ->
        GlyphPaths.byName.getValue(glyph.name).map { PathParser().parsePathString(it).toPath() }
    }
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
        val centerX = this.size.width / 2f
        scale(scaleX = if (mirror) -1f else 1f, scaleY = 1f, pivot = Offset(centerX, 0f)) {
            scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                val style = Stroke(width = GRID * ComponentSizes.GlyphStrokeFraction, cap = StrokeCap.Round, join = StrokeJoin.Round)
                parsedGlyphs.getValue(glyph).forEach { path -> drawPath(path, tint, style = style) }
            }
        }
    }
}

private const val GRID = 24f
