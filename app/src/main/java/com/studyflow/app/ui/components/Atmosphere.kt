package com.studyflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.LayoutDirection
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * The atmosphere behind a screen: the background color with two soft brand glows (one at the top end, one low
 * at the start) and a few very faint wave lines. It is static and cheap: the brushes and wave paths are built
 * once per size (not on every frame), there is no blur and no image. It works the same in both themes. The
 * glows and waves sit on the end side, so in Arabic they appear on the left, which keeps the picture balanced
 * against right-aligned text.
 *
 * Put a screen's content inside it, and use it once per screen, not inside cards. Text stays readable on top:
 * the glow strengths are limited by a unit test that checks every text color against the strongest glow.
 */
@Composable
fun StudyFlowBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = StudyFlowTheme.colors
    val spec = remember(colors) { colors.backdropSpec() }
    Box(
        modifier = modifier
            .background(colors.background)
            .drawWithCache {
                val mirror = layoutDirection == LayoutDirection.Rtl
                val top = Brush.radialGradient(
                    colors = listOf(spec.glowTop, Color.Transparent),
                    center = Offset(size.width * GLOW_TOP_X, 0f),
                    radius = size.width * GLOW_RADIUS,
                )
                val bottom = Brush.radialGradient(
                    colors = listOf(spec.glowBottom, Color.Transparent),
                    center = Offset(0f, size.height * GLOW_BOTTOM_Y),
                    radius = size.width * GLOW_RADIUS,
                )
                val paths = wavePaths(size.width, size.height * BACKDROP_WAVE_REACH)
                val waveBrush = waveBrush(spec.waveColor, size.width)
                val stroke = Stroke(width = ComponentSizes.WaveStroke.toPx())
                onDrawBehind {
                    withTransform({ if (mirror) scale(-1f, 1f, pivot = Offset(size.width / 2f, 0f)) }) {
                        drawRect(brush = top)
                        drawRect(brush = bottom)
                        paths.forEach { drawPath(it, waveBrush, style = stroke) }
                    }
                }
            },
        content = content,
    )
}

/**
 * Three flowing lines that sweep in from the end edge and fade out toward the start. Drawn for left-to-right
 * layouts; callers mirror the canvas in right-to-left.
 */
internal fun wavePaths(width: Float, height: Float): List<Path> = List(WAVE_COUNT) { i ->
    val drop = height * WAVE_STEP * i
    Path().apply {
        moveTo(width, height * WAVE_START_Y + drop)
        cubicTo(
            width * WAVE_C1_X, height * WAVE_C1_Y + drop,
            width * WAVE_C2_X, height * WAVE_C2_Y + drop,
            0f, height * WAVE_END_Y + drop,
        )
    }
}

/** The brush that fades a wave in toward the end edge. */
internal fun waveBrush(color: Color, width: Float): Brush =
    Brush.horizontalGradient(colors = listOf(Color.Transparent, color), startX = 0f, endX = width)

private const val GLOW_TOP_X = 0.9f
private const val GLOW_BOTTOM_Y = 0.78f
private const val GLOW_RADIUS = 0.95f
private const val BACKDROP_WAVE_REACH = 0.42f
private const val WAVE_COUNT = 3
private const val WAVE_STEP = 0.09f
private const val WAVE_START_Y = 0.12f
private const val WAVE_C1_X = 0.7f
private const val WAVE_C1_Y = 0.0f
private const val WAVE_C2_X = 0.4f
private const val WAVE_C2_Y = 0.5f
private const val WAVE_END_Y = 0.34f
