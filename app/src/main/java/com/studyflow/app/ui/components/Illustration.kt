package com.studyflow.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import com.studyflow.app.ui.theme.StudyFlowTheme

/**
 * A small drawn picture for empty states: two sheets of paper, the front one in the brand gradient with a few
 * lines of text and a check badge, a soft glow behind them and three little sparkles. It is made only of
 * StudyFlow color tokens, so it follows the light and dark themes, and it is plain vector drawing (no image,
 * no animation, nothing to download). It is decorative, so screen readers skip it; the title and message of the
 * empty state carry the meaning. The picture is not mirrored in Arabic because it has no direction.
 */
@Composable
fun StudyFlowEmptyIllustration(
    modifier: Modifier = Modifier,
    size: Dp = ComponentSizes.IllustrationSize,
) {
    val colors = StudyFlowTheme.colors
    val glow = colors.brandGradientStart.copy(alpha = ComponentAlphas.TileTop)
    val sheetFill = colors.surfaceHigh
    val sheetBorder = colors.outline
    val frontFill = Brush.linearGradient(colors.progressColors())
    val ink = colors.onGradientButton.copy(alpha = ComponentAlphas.ProgressHead)
    val badgeFill = colors.surface
    val badgeRing = colors.accent
    val sparkleA = colors.accent
    val sparkleB = colors.primary
    val sparkleC = colors.textSecondary
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        fun at(x: Float, y: Float) = Offset(x * s, y * s)

        drawCircle(
            brush = Brush.radialGradient(listOf(glow, Color.Transparent), center = at(0.5f, 0.55f), radius = s * 0.5f),
            radius = s * 0.5f,
            center = at(0.5f, 0.55f),
        )

        // Back sheet, tilted the other way.
        rotate(degrees = BACK_TILT, pivot = at(0.55f, 0.5f)) {
            val topLeft = at(0.55f - SHEET_W / 2f, 0.5f - SHEET_H / 2f)
            val corner = CornerRadius(s * SHEET_CORNER)
            drawRoundRect(sheetFill, topLeft, Size(s * SHEET_W, s * SHEET_H), corner)
            drawRoundRect(sheetBorder, topLeft, Size(s * SHEET_W, s * SHEET_H), corner, style = Stroke(width = s * HAIRLINE))
        }

        // Front sheet with its lines.
        rotate(degrees = FRONT_TILT, pivot = at(0.45f, 0.52f)) {
            val topLeft = at(0.45f - SHEET_W / 2f, 0.52f - SHEET_H / 2f)
            drawRoundRect(frontFill, topLeft, Size(s * SHEET_W, s * SHEET_H), CornerRadius(s * SHEET_CORNER))
            val lineStart = topLeft.x + s * LINE_INSET
            LINES.forEachIndexed { index, length ->
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(lineStart, topLeft.y + s * (LINE_FIRST_Y + index * LINE_STEP)),
                    size = Size(s * length, s * LINE_THICKNESS),
                    cornerRadius = CornerRadius(s * LINE_THICKNESS),
                )
            }
        }

        // Check badge on the front sheet's lower corner.
        val badge = at(0.69f, 0.74f)
        drawCircle(badgeFill, radius = s * BADGE_RADIUS, center = badge)
        drawCircle(badgeRing, radius = s * BADGE_RADIUS, center = badge, style = Stroke(width = s * BADGE_RING))
        val check = Path().apply {
            moveTo(badge.x - s * CHECK_A, badge.y)
            lineTo(badge.x - s * CHECK_B, badge.y + s * CHECK_B)
            lineTo(badge.x + s * CHECK_A, badge.y - s * CHECK_B)
        }
        drawPath(check, badgeRing, style = Stroke(width = s * CHECK_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))

        drawSparkle(sparkleA, at(0.82f, 0.2f), s * SPARKLE_LARGE)
        drawSparkle(sparkleB, at(0.16f, 0.3f), s * SPARKLE_MEDIUM)
        drawSparkle(sparkleC, at(0.87f, 0.52f), s * SPARKLE_SMALL)
    }
}

/** A four-point star with curved sides. */
private fun DrawScope.drawSparkle(color: Color, center: Offset, radius: Float) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        cubicTo(center.x, center.y, center.x, center.y, center.x + radius, center.y)
        cubicTo(center.x, center.y, center.x, center.y, center.x, center.y + radius)
        cubicTo(center.x, center.y, center.x, center.y, center.x - radius, center.y)
        cubicTo(center.x, center.y, center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

private const val BACK_TILT = 9f
private const val FRONT_TILT = -7f
private const val SHEET_W = 0.46f
private const val SHEET_H = 0.58f
private const val SHEET_CORNER = 0.07f
private const val HAIRLINE = 0.008f
private const val LINE_INSET = 0.07f
private const val LINE_FIRST_Y = 0.12f
private const val LINE_STEP = 0.1f
private const val LINE_THICKNESS = 0.035f
private val LINES = listOf(0.3f, 0.3f, 0.18f)
private const val BADGE_RADIUS = 0.1f
private const val BADGE_RING = 0.014f
private const val CHECK_A = 0.045f
private const val CHECK_B = 0.025f
private const val CHECK_STROKE = 0.022f
private const val SPARKLE_LARGE = 0.075f
private const val SPARKLE_MEDIUM = 0.05f
private const val SPARKLE_SMALL = 0.035f
