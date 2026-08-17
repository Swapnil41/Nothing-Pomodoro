package com.nothing.nothingpomodoro.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.nothing.nothingpomodoro.ui.interaction.smoothClick
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import kotlin.math.PI
import kotlin.math.sin

private const val MORPH_MS = 280

/** Glyph contraction at the midpoint, so the shape gathers before re-forming. */
private const val GATHER = 0.12f

private const val RING_PEAK_ALPHA = 0.30f
private const val RING_START_RADIUS = 0.40f
private const val RING_END_RADIUS = 0.52f

/**
 * The timer's play/pause control, drawn as one shape so the container and the glyph transform
 * continuously in both directions.
 *
 * A single driver runs from 0 (running: circle, two bars) to 1 (stopped: rounded square, triangle).
 * Both glyph states are modelled as a pair of quadrilaterals with paired vertices, so the bars
 * genuinely become the triangle: the left bar widens into the triangle's left half while the right
 * bar's outer corners converge on the tip, and the gap between them closes until the two halves
 * fuse. Both halves go into one [Path] so the fused state rasterises as a union with no seam along
 * the join.
 */
@Composable
fun PlayPauseMorphButton(
    isRunning: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    buttonSize: Dp = adp(50),
    iconSize: Dp = adp(30),
    iconColor: Color = PaperWhite,
    playCornerRadius: Dp = adp(12),
    ringStrokeWidth: Dp = adp(1.5f),
    // The bars are symmetric so they sit dead centre; the triangle keeps a small rightward nudge so
    // its left-leaning mass still reads as centred.
    pauseGlyphOffsetX: Dp = adp(0),
    playGlyphOffsetX: Dp = adp(1.5f)
) {
    val progress by animateFloatAsState(
        targetValue = if (isRunning) 0f else 1f,
        animationSpec = tween(durationMillis = MORPH_MS, easing = FastOutSlowInEasing),
        label = "playPauseMorph"
    )

    Canvas(
        modifier = modifier
            .size(buttonSize)
            .smoothClick(onClick = onClick)
    ) {
        val p = progress
        val icon = iconSize.toPx()
        val corner = lerp(size.minDimension / 2f, playCornerRadius.toPx(), p)

        drawRoundRect(
            color = containerColor,
            cornerRadius = CornerRadius(corner, corner)
        )

        val centre = Offset(
            x = size.width / 2f + lerp(pauseGlyphOffsetX.toPx(), playGlyphOffsetX.toPx(), p),
            y = size.height / 2f
        )

        val ringAlpha = RING_PEAK_ALPHA * sin(PI * p).toFloat()
        if (ringAlpha > 0.01f) {
            drawCircle(
                color = iconColor.copy(alpha = ringAlpha),
                radius = lerp(RING_START_RADIUS, RING_END_RADIUS, p) * icon,
                center = centre,
                style = Stroke(width = ringStrokeWidth.toPx())
            )
        }

        val glyph = Path()
        val scale = 1f - GATHER * sin(PI * p).toFloat()
        listOf(true, false).forEach { leftHalf ->
            val from = pauseQuad(icon, leftHalf)
            val to = playQuad(icon, leftHalf)
            glyph.addRoundedPolygon(
                points = List(4) { i ->
                    val v = Offset(
                        x = lerp(from.points[i].x, to.points[i].x, p),
                        y = lerp(from.points[i].y, to.points[i].y, p)
                    )
                    centre + (v - Offset(icon / 2f, icon / 2f)) * scale
                },
                radii = List(4) { i -> lerp(from.radii[i], to.radii[i], p) * scale }
            )
        }
        drawPath(path = glyph, color = iconColor)
    }
}

/** A quadrilateral with a rounding radius per corner, ordered clockwise from the top-left. */
private class Quad(val points: List<Offset>, val radii: List<Float>)

/** One of the two pause bars, in an [icon]-sided box. */
private fun pauseQuad(icon: Float, leftHalf: Boolean): Quad {
    val barWidth = 0.28f * icon
    val gap = 0.18f * icon
    val left = (icon - (barWidth * 2f + gap)) / 2f + if (leftHalf) 0f else barWidth + gap
    val right = left + barWidth
    val radius = 0.15f * icon
    return Quad(
        points = listOf(
            Offset(left, 0f),
            Offset(right, 0f),
            Offset(right, icon),
            Offset(left, icon)
        ),
        radii = List(4) { radius }
    )
}

/** The matching half of the play triangle, split down its vertical midline. */
private fun playQuad(icon: Float, leftHalf: Boolean): Quad {
    val width = 0.80f * icon
    val left = (icon - width) / 2f
    val apexX = left + width
    val apexY = icon / 2f
    val seamX = left + width / 2f
    val seamTop = Offset(seamX, icon / 4f)
    val seamBottom = Offset(seamX, icon * 3f / 4f)
    val tipRadius = 0.10f * width
    val leftRadius = 0.25f * width

    return if (leftHalf) {
        Quad(
            points = listOf(Offset(left, 0f), seamTop, seamBottom, Offset(left, icon)),
            radii = listOf(leftRadius, 0f, 0f, leftRadius)
        )
    } else {
        // The tip keeps two vertices a hair apart so it rounds outward to apexX instead of
        // collapsing into a zero-length edge.
        val spread = tipRadius * 0.5f
        Quad(
            points = listOf(
                seamTop,
                Offset(apexX, apexY - spread),
                Offset(apexX, apexY + spread),
                seamBottom
            ),
            radii = listOf(0f, tipRadius, tipRadius, 0f)
        )
    }
}

/**
 * Appends [points] as a closed subpath, rounding each corner by the matching entry in [radii] with
 * a quadratic through the vertex. Radii are clamped to half of each adjoining edge so short edges
 * degrade gracefully as the shape morphs.
 */
private fun Path.addRoundedPolygon(points: List<Offset>, radii: List<Float>) {
    val n = points.size
    var started = false

    fun step(to: Offset) {
        if (started) {
            lineTo(to.x, to.y)
        } else {
            moveTo(to.x, to.y)
            started = true
        }
    }

    for (i in 0 until n) {
        val v = points[i]
        val toPrev = points[(i - 1 + n) % n] - v
        val toNext = points[(i + 1) % n] - v
        val lenPrev = toPrev.getDistance()
        val lenNext = toNext.getDistance()

        if (lenPrev < 0.01f || lenNext < 0.01f) {
            step(v)
            continue
        }

        val r = minOf(radii[i], lenPrev / 2f, lenNext / 2f)
        step(v + toPrev * (r / lenPrev))
        val exit = v + toNext * (r / lenNext)
        if (r > 0.01f) quadraticTo(v.x, v.y, exit.x, exit.y) else lineTo(exit.x, exit.y)
    }
    close()
}
