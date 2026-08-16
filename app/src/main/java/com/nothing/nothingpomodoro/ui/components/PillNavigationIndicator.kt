package com.nothing.nothingpomodoro.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.PaperWhite

private const val INDICATOR_MORPH_MS = 320

/**
 * Leading edge covers its travel over the opening [LEAD_END] of the timeline, the trailing edge
 * departs at [TRAIL_START]. The narrow overlap keeps the two halves continuous while still letting
 * the capsule reach the full span of both slots around the midpoint.
 */
private const val LEAD_END = 0.55f
private const val TRAIL_START = 0.45f

/** Hairline tolerance so a slot counts as covered despite float rounding on the capsule edges. */
private const val COVER_EPSILON_PX = 0.5f

/**
 * Two-slot navigation indicator that morphs between slots the way Nothing OS does: an inactive dot
 * sits permanently in each slot and a single active capsule is drawn over them. The capsule's
 * leading edge reaches the destination before the trailing edge leaves the origin, so it stretches
 * to span both slots at the midpoint and then contracts back into a dot.
 *
 * Edges are addressed by screen side rather than by travel direction, which makes the reverse
 * transition an exact mirror and lets an interrupted transition retrace continuously.
 */
@Composable
fun PillNavigationIndicator(
    secondSlotActive: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier,
    dotSize: Dp = adp(8),
    slotSpacing: Dp = adp(4),
    activeColor: Color = PaperWhite,
    inactiveColor: Color = Black
) {
    val progress by animateFloatAsState(
        targetValue = if (secondSlotActive) 1f else 0f,
        animationSpec = tween(durationMillis = INDICATOR_MORPH_MS, easing = LinearEasing),
        label = "pillNavIndicator"
    )

    Canvas(
        modifier = modifier
            .width(dotSize * 2 + slotSpacing)
            .height(dotSize)
    ) {
        if (!visible) return@Canvas

        val diameter = size.height
        val radius = diameter / 2f
        val travel = size.width - diameter

        val lead = FastOutSlowInEasing.transform((progress / LEAD_END).coerceIn(0f, 1f))
        val trail = FastOutSlowInEasing.transform(
            ((progress - TRAIL_START) / (1f - TRAIL_START)).coerceIn(0f, 1f)
        )
        val left = trail * travel
        val right = diameter + lead * travel

        // Skipping fully covered slots avoids an antialiased fringe where the capsule's edge lands
        // exactly on a dot's edge, which is the case whenever the indicator is at rest.
        if (left > COVER_EPSILON_PX || right < diameter - COVER_EPSILON_PX) {
            drawCircle(inactiveColor, radius, Offset(radius, radius))
        }
        if (left > travel + COVER_EPSILON_PX || right < size.width - COVER_EPSILON_PX) {
            drawCircle(inactiveColor, radius, Offset(size.width - radius, radius))
        }

        drawRoundRect(
            color = activeColor,
            topLeft = Offset(left, 0f),
            size = Size(right - left, diameter),
            cornerRadius = CornerRadius(radius, radius)
        )
    }
}
