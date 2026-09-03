package com.nothing.nothingpomodoro.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.TypedValue
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

data class PlayPauseMorphFrame(
    val progress: Float,
    val expanded: Bitmap,
    val compact: Bitmap
)

/** Renders one frame of the play/pause morph (0 = circle + pause, 1 = rounded square + play). */
internal object PlayPauseMorphBitmap {
    const val RED_BG = 0xFFD71921.toInt()
    const val GLYPH_ON_RED = 0xFFFFFFFF.toInt()
    const val EXPANDED_WIDTH_DP = 44f
    const val EXPANDED_HEIGHT_DP = 43f
    const val COMPACT_SIZE_DP = 32f
    private const val GATHER = 0.12f
    /** Matches [FrontPageScreen] `PLAY_PAUSE_CORNER_RADIUS_DP` / button size (12dp at 50dp). */
    private const val PLAY_CORNER_FRACTION = 12f / 50f
    private const val ICON_FRACTION = 0.50f
    private const val PLAY_GLYPH_OFFSET_DP = 1.5f

    fun renderFrames(
        context: Context,
        progressValues: List<Float>,
        bgColor: Int,
        glyphColor: Int
    ): List<PlayPauseMorphFrame> =
        progressValues.map { progress ->
            PlayPauseMorphFrame(
                progress = progress,
                expanded = draw(
                    context = context,
                    progress = progress,
                    widthDp = EXPANDED_WIDTH_DP,
                    heightDp = EXPANDED_HEIGHT_DP,
                    bgColor = bgColor,
                    glyphColor = glyphColor
                ),
                compact = draw(
                    context = context,
                    progress = progress,
                    widthDp = COMPACT_SIZE_DP,
                    heightDp = COMPACT_SIZE_DP,
                    bgColor = bgColor,
                    glyphColor = glyphColor
                )
            )
        }

    fun draw(
        context: Context,
        progress: Float,
        widthDp: Float,
        heightDp: Float,
        bgColor: Int,
        glyphColor: Int
    ): Bitmap {
        val width = px(context, widthDp)
        val height = px(context, heightDp)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val p = progress.coerceIn(0f, 1f)

        val minDim = min(width, height).toFloat()
        val playCorner = PLAY_CORNER_FRACTION * minDim
        val corner = lerp(minDim / 2f, playCorner, p)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), corner, corner, bgPaint)

        val icon = minDim * ICON_FRACTION
        val centreX = width / 2f + lerp(0f, dp(context, PLAY_GLYPH_OFFSET_DP), p)
        val centreY = height / 2f
        val scale = 1f - GATHER * sin(PI * p).toFloat()

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor }
        val glyph = Path()
        listOf(true, false).forEach { leftHalf ->
            val from = pauseQuad(icon, leftHalf)
            val to = playQuad(icon, leftHalf)
            glyph.addRoundedPolygon(
                points = List(4) { i ->
                    val (fromX, fromY) = from.points[i]
                    val (toX, toY) = to.points[i]
                    val vx = lerp(fromX, toX, p)
                    val vy = lerp(fromY, toY, p)
                    val ox = centreX + (vx - icon / 2f) * scale
                    val oy = centreY + (vy - icon / 2f) * scale
                    Pair(ox, oy)
                },
                radii = List(4) { i -> lerp(from.radii[i], to.radii[i], p) * scale }
            )
        }
        canvas.drawPath(glyph, glyphPaint)
        return bitmap
    }

    private data class Quad(val points: List<Pair<Float, Float>>, val radii: List<Float>)

    private fun pauseQuad(icon: Float, leftHalf: Boolean): Quad {
        val barWidth = 0.28f * icon
        val gap = 0.18f * icon
        val left = (icon - (barWidth * 2f + gap)) / 2f + if (leftHalf) 0f else barWidth + gap
        val right = left + barWidth
        val radius = 0.15f * icon
        return Quad(
            points = listOf(
                left to 0f,
                right to 0f,
                right to icon,
                left to icon
            ),
            radii = List(4) { radius }
        )
    }

    private fun playQuad(icon: Float, leftHalf: Boolean): Quad {
        val width = 0.80f * icon
        val left = (icon - width) / 2f
        val apexX = left + width
        val apexY = icon / 2f
        val seamX = left + width / 2f
        val seamTopX = seamX
        val seamTopY = icon / 4f
        val seamBottomX = seamX
        val seamBottomY = icon * 3f / 4f
        val tipRadius = 0.10f * width
        val leftRadius = 0.25f * width

        return if (leftHalf) {
            Quad(
                points = listOf(
                    left to 0f,
                    seamTopX to seamTopY,
                    seamBottomX to seamBottomY,
                    left to icon
                ),
                radii = listOf(leftRadius, 0f, 0f, leftRadius)
            )
        } else {
            val spread = tipRadius * 0.5f
            Quad(
                points = listOf(
                    seamTopX to seamTopY,
                    apexX to (apexY - spread),
                    apexX to (apexY + spread),
                    seamBottomX to seamBottomY
                ),
                radii = listOf(0f, tipRadius, tipRadius, 0f)
            )
        }
    }

    private fun Path.addRoundedPolygon(points: List<Pair<Float, Float>>, radii: List<Float>) {
        val n = points.size
        var started = false

        fun step(x: Float, y: Float) {
            if (started) lineTo(x, y) else { moveTo(x, y); started = true }
        }

        for (i in 0 until n) {
            val (vx, vy) = points[i]
            val (prevX, prevY) = points[(i - 1 + n) % n]
            val (nextX, nextY) = points[(i + 1) % n]
            val toPrevX = prevX - vx
            val toPrevY = prevY - vy
            val toNextX = nextX - vx
            val toNextY = nextY - vy
            val lenPrev = hypot(toPrevX, toPrevY)
            val lenNext = hypot(toNextX, toNextY)

            if (lenPrev < 0.01f || lenNext < 0.01f) {
                step(vx, vy)
                continue
            }

            val r = minOf(radii[i], lenPrev / 2f, lenNext / 2f)
            step(vx + toPrevX * (r / lenPrev), vy + toPrevY * (r / lenPrev))
            val exitX = vx + toNextX * (r / lenNext)
            val exitY = vy + toNextY * (r / lenNext)
            if (r > 0.01f) quadTo(vx, vy, exitX, exitY) else lineTo(exitX, exitY)
        }
        close()
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun px(context: Context, dp: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        ).toInt().coerceAtLeast(1)

    private fun dp(context: Context, dp: Float): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        )
}
