package com.nothing.nothingpomodoro.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.SignatureRed
import kotlinx.coroutines.delay

private const val HOURGLASS_WIDTH_DP = 100
private const val HOURGLASS_HEIGHT_DP = 144

private const val ART_WIDTH = 2150f
private const val ART_HEIGHT = 3092f
private const val DOT_RADIUS = 215f
private const val NECK_X = 1075f
private const val NECK_Y = 1546f

private val IconWhite = Color(0xFFFFFEFE)

private data class Slot(val x: Float, val y: Float)

/**
 * Top empties layer by layer from the neck upward, left → right inside each layer.
 * Bottom fills from the last line upward, so sand piles on the floor first.
 */
private val TopSources = listOf(
    Slot(860f, 1331f), Slot(1290f, 1331f),
    Slot(645f, 959f), Slot(1075f, 959f), Slot(1505f, 959f),
    Slot(430f, 587f), Slot(860f, 587f), Slot(1290f, 587f), Slot(1720f, 587f),
    Slot(215f, 215f), Slot(645f, 215f), Slot(1075f, 215f), Slot(1505f, 215f), Slot(1935f, 215f)
)

private val BottomTargets = listOf(
    Slot(215f, 2877f), Slot(645f, 2877f), Slot(1075f, 2877f), Slot(1505f, 2877f), Slot(1935f, 2877f),
    Slot(430f, 2505f), Slot(860f, 2505f), Slot(1290f, 2505f), Slot(1720f, 2505f),
    Slot(645f, 2133f), Slot(1075f, 2133f), Slot(1505f, 2133f),
    Slot(860f, 1761f), Slot(1290f, 1761f)
)

/** Y of each bottom layer, neck → floor. Falling grains pass through these on the way down. */
private val BottomRowYs = floatArrayOf(1761f, 2133f, 2505f, 2877f)

private const val DROP_COUNT = 14
private const val LEAVE_AT = 0.04f
private const val ARRIVE_AT = 0.92f

/** Extra beat after each finished layer so the next row waits its turn. */
private val LayerSizes = intArrayOf(2, 3, 4, 5)
private const val LAYER_GAP = 0.5f

private val DropTiming: Pair<FloatArray, Float> = run {
    val starts = FloatArray(DROP_COUNT)
    var time = 0f
    var index = 0
    LayerSizes.forEachIndexed { layer, size ->
        if (layer > 0) time += LAYER_GAP
        repeat(size) {
            starts[index] = time
            time += 1f
            index++
        }
    }
    val total = time
    Pair(FloatArray(DROP_COUNT) { starts[it] / total }, 1f / total)
}

private fun dropLocal(progress: Float, index: Int): Float {
    return ((progress - DropTiming.first[index]) / DropTiming.second).coerceIn(0f, 1f)
}

/** Down the column through every white layer, then across into the target slot. */
private fun fallingPosition(from: Slot, to: Slot, t: Float): Offset {
    val points = ArrayList<Offset>(8)
    points.add(Offset(from.x, from.y))
    points.add(Offset(NECK_X, NECK_Y))
    for (y in BottomRowYs) {
        if (y < to.y - 0.5f) points.add(Offset(NECK_X, y))
    }
    points.add(Offset(NECK_X, to.y))
    if (kotlin.math.abs(to.x - NECK_X) > 0.5f) {
        points.add(Offset(to.x, to.y))
    }

    val segments = points.size - 1
    val x = t.coerceIn(0f, 1f) * segments
    val i = x.toInt().coerceAtMost(segments - 1)
    val local = x - i
    val a = points[i]
    val b = points[i + 1]
    return Offset(lerp(a.x, b.x, local), lerp(a.y, b.y, local))
}

/**
 * Cold-start overlay: red sand drips through the neck one grain at a time,
 * layer by layer, then fades onto the front page.
 */
@Composable
fun HourglassOpenSplash(
    modifier: Modifier = Modifier,
    onFinished: () -> Unit
) {
    val finished = rememberUpdatedState(onFinished)
    val progress = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        delay(40)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1600, easing = LinearEasing)
        )
        delay(140)
        fade.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
        )
        finished.value()
    }

    Box(
        modifier = modifier
            .background(Black)
            .graphicsLayer { alpha = fade.value },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(HOURGLASS_WIDTH_DP.dp, HOURGLASS_HEIGHT_DP.dp)) {
            val scale = size.height / ART_HEIGHT
            val offsetX = (size.width - ART_WIDTH * scale) / 2f
            val p = progress.value
            val radius = DOT_RADIUS * scale

            fun drawDot(slot: Slot, color: Color) {
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(offsetX + slot.x * scale, slot.y * scale)
                )
            }

            TopSources.forEachIndexed { i, slot ->
                drawDot(slot, if (dropLocal(p, i) > LEAVE_AT) IconWhite else SignatureRed)
            }
            BottomTargets.forEachIndexed { i, slot ->
                drawDot(slot, if (dropLocal(p, i) >= ARRIVE_AT) SignatureRed else IconWhite)
            }

            for (i in 0 until DROP_COUNT) {
                val t = dropLocal(p, i)
                if (t <= LEAVE_AT || t >= ARRIVE_AT) continue
                val local = (t - LEAVE_AT) / (ARRIVE_AT - LEAVE_AT)
                val pos = fallingPosition(TopSources[i], BottomTargets[i], local)
                drawCircle(
                    color = SignatureRed,
                    radius = radius,
                    center = Offset(offsetX + pos.x * scale, pos.y * scale)
                )
            }
        }
    }
}
