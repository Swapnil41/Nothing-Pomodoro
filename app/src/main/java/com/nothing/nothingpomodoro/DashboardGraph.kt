package com.nothing.nothingpomodoro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphEngine
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphModel
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import com.nothing.nothingpomodoro.ui.theme.SignatureRed
import kotlin.math.roundToInt

private val GraphLineColor = Color(0xFF666666)
private val SelectedActivityDotColor = Color(0xFF808080)
private val SelectedBreakDotColor = Color(0xFF800000)

private const val GRAPH_GROW_ANIMATION_MS = 450
private const val GRAPH_SWIPE_THRESHOLD_PX = 80f

private fun Modifier.dashboardGraphSwipe(
    onSwipePreviousWeek: () -> Unit,
    onSwipeNextWeek: () -> Unit
): Modifier = pointerInput(onSwipePreviousWeek, onSwipeNextWeek) {
    var dragTotal = 0f
    detectHorizontalDragGestures(
        onDragStart = { dragTotal = 0f },
        onHorizontalDrag = { _, dragAmount -> dragTotal += dragAmount },
        onDragEnd = {
            when {
                dragTotal < -GRAPH_SWIPE_THRESHOLD_PX -> onSwipeNextWeek()
                dragTotal > GRAPH_SWIPE_THRESHOLD_PX -> onSwipePreviousWeek()
            }
            dragTotal = 0f
        },
        onDragCancel = { dragTotal = 0f }
    )
}

/** Bottom dot on baseline; centers spaced 2×radius (continuous LED strip). */
private fun DrawScope.drawConnectedDotColumn(
    centerX: Float,
    activeDots: Int,
    color: Color,
    dotRadius: Float,
    chartBottom: Float
) {
    if (activeDots <= 0) return
    for (indexFromBottom in 1..activeDots) {
        val y = chartBottom - dotRadius - (indexFromBottom - 1) * 2f * dotRadius
        drawCircle(color = color, radius = dotRadius, center = Offset(centerX, y))
    }
}

@Composable
private fun YAxisLabels(
    labels: List<String>,
    guideLineSeconds: List<Int>,
    maxScaleSeconds: Int,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val plotHeight = maxHeight
        val labelHalfHeight = adp(7)
        labels.forEachIndexed { index, label ->
            val seconds = guideLineSeconds.getOrElse(index) { 0 }
            val yFromTop = if (maxScaleSeconds > 0) {
                plotHeight * (1f - seconds.toFloat() / maxScaleSeconds.toFloat())
            } else {
                plotHeight
            }
            Text(
                text = label,
                color = PaperWhite,
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = yFromTop - labelHalfHeight)
            )
        }
    }
}

@Composable
private fun XAxisLabels(
    dayLabels: List<String>,
    dayColumnGap: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dayColumnGap)
    ) {
        dayLabels.forEach { day ->
            Text(
                text = day,
                color = PaperWhite,
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun DashboardGraph(
    model: DashboardGraphModel,
    selectedWeekDayIndex: Int = 0,
    onDayColumnClick: (weekDayIndex: Int) -> Unit = {},
    onSwipePreviousWeek: () -> Unit = {},
    onSwipeNextWeek: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val graphHeight = adp(148)
    val yAxisWidth = adp(32)
    val plotHorizontalPadding = adp(4)
    val dayColumnGap = adp(10)
    val columnGap = adp(5)
    val tickLength = adp(6)
    val lineStrokeWidth = adp(2)
    val maxDotRadiusCap = adp(5f)
    val canvasEndPadding = adp(6)

    val growProgress = remember { Animatable(0f) }
    LaunchedEffect(model.renderSignature) {
        growProgress.snapTo(0f)
        growProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = GRAPH_GROW_ANIMATION_MS,
                easing = FastOutSlowInEasing
            )
        )
    }
    val progress = growProgress.value.coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .dashboardGraphSwipe(
                    onSwipePreviousWeek = onSwipePreviousWeek,
                    onSwipeNextWeek = onSwipeNextWeek
                ),
            verticalAlignment = Alignment.Top
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(graphHeight)
                    .padding(end = canvasEndPadding)
                    .pointerInput(onDayColumnClick, dayColumnGap, plotHorizontalPadding) {
                        detectTapGestures { tapOffset ->
                            val chartLeft = plotHorizontalPadding.toPx()
                            val chartRight = size.width - plotHorizontalPadding.toPx()
                            val dayColumnGapPx = dayColumnGap.toPx()
                            val plotWidth = chartRight - chartLeft
                            val daySlotWidth = (plotWidth - dayColumnGapPx * 6f) / 7f
                            val x = tapOffset.x
                            for (dayIndex in 0 until 7) {
                                val slotStart =
                                    chartLeft + dayIndex * (daySlotWidth + dayColumnGapPx)
                                val slotEnd = slotStart + daySlotWidth
                                if (x in slotStart..slotEnd) {
                                    onDayColumnClick(dayIndex)
                                    break
                                }
                            }
                        }
                    }
            ) {
                val chartLeft = plotHorizontalPadding.toPx()
                val chartRight = size.width - plotHorizontalPadding.toPx()
                val chartBottom = size.height
                val chartHeight = chartBottom

                val dotRadiusPx = maxDotRadiusCap.toPx()
                val maxScale = model.maxScaleSeconds.toFloat()

                val lineStroke = lineStrokeWidth.toPx()

                fun durationLineY(durationSeconds: Int): Float {
                    if (maxScale <= 0f) return chartBottom
                    return chartBottom - (durationSeconds / maxScale) * chartHeight
                }

                model.guideLineSeconds.forEach { seconds ->
                    val y = durationLineY(seconds)
                    drawLine(
                        color = GraphLineColor,
                        start = Offset(chartLeft, y),
                        end = Offset(chartRight, y),
                        strokeWidth = lineStroke
                    )
                }

                val dayColumnGapPx = dayColumnGap.toPx()
                val plotWidth = chartRight - chartLeft
                val daySlotWidth = (plotWidth - dayColumnGapPx * 6f) / 7f
                fun dayCenterX(dayIndex: Int): Float =
                    chartLeft + dayIndex * (daySlotWidth + dayColumnGapPx) + daySlotWidth / 2f

                for (day in 0 until 7) {
                    val centerX = dayCenterX(day)
                    drawLine(
                        color = GraphLineColor,
                        start = Offset(centerX, chartBottom),
                        end = Offset(centerX, chartBottom + tickLength.toPx()),
                        strokeWidth = lineStroke
                    )
                }

                val maxDotsInChart = DashboardGraphEngine.proportionalDotCount(
                    durationSeconds = model.maxScaleSeconds,
                    maxScaleSeconds = model.maxScaleSeconds,
                    chartHeightPx = chartHeight,
                    dotRadiusPx = dotRadiusPx
                ).coerceAtLeast(1)

                val pairGapPx = columnGap.toPx()
                model.dayColumns.forEachIndexed { day, column ->
                    val activityTarget = DashboardGraphEngine.proportionalDotCount(
                        durationSeconds = column.activitySeconds,
                        maxScaleSeconds = model.maxScaleSeconds,
                        chartHeightPx = chartHeight,
                        dotRadiusPx = dotRadiusPx
                    )
                    val breakTarget = DashboardGraphEngine.proportionalDotCount(
                        durationSeconds = column.breakSeconds,
                        maxScaleSeconds = model.maxScaleSeconds,
                        chartHeightPx = chartHeight,
                        dotRadiusPx = dotRadiusPx
                    )
                    val activityDots = (activityTarget * progress)
                        .roundToInt()
                        .coerceAtMost(maxDotsInChart)
                    val breakDots = (breakTarget * progress)
                        .roundToInt()
                        .coerceAtMost(maxDotsInChart)
                    val centerX = dayCenterX(day)
                    val isSelected = day == selectedWeekDayIndex
                    val activityColor = if (isSelected) SelectedActivityDotColor else PaperWhite
                    val breakColor = if (isSelected) SelectedBreakDotColor else SignatureRed
                    // Centers sit one radius + half the gap apart so columns do not overlap.
                    val columnOffset = dotRadiusPx + pairGapPx / 2f
                    drawConnectedDotColumn(
                        centerX = centerX - columnOffset,
                        activeDots = activityDots,
                        color = activityColor,
                        dotRadius = dotRadiusPx,
                        chartBottom = chartBottom
                    )
                    drawConnectedDotColumn(
                        centerX = centerX + columnOffset,
                        activeDots = breakDots,
                        color = breakColor,
                        dotRadius = dotRadiusPx,
                        chartBottom = chartBottom
                    )
                }
            }

            YAxisLabels(
                labels = model.yAxisLabels,
                guideLineSeconds = model.guideLineSeconds,
                maxScaleSeconds = model.maxScaleSeconds,
                modifier = Modifier
                    .width(yAxisWidth)
                    .height(graphHeight)
            )
        }

        XAxisLabels(
            dayLabels = model.xAxisDayLabels,
            dayColumnGap = dayColumnGap,
            modifier = Modifier
                .fillMaxWidth()
                .dashboardGraphSwipe(
                    onSwipePreviousWeek = onSwipePreviousWeek,
                    onSwipeNextWeek = onSwipeNextWeek
                )
                .padding(
                    start = plotHorizontalPadding,
                    end = yAxisWidth + canvasEndPadding,
                    top = adp(10)
                )
        )
    }
}
