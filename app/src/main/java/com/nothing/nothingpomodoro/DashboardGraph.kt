package com.nothing.nothingpomodoro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import com.nothing.nothingpomodoro.ui.preview.PREVIEW_DEVICE_1080x2392
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import com.nothing.nothingpomodoro.ui.theme.SignatureRed

private val GraphLineColor = Color(0xFF666666)

/** Max active dots you plan to show; used to size circles so the tallest stack fits the plot height. */
private const val DOTS_PER_COLUMN = 16

private data class WeekDayDots(
    val activityDots: Int,
    val breakDots: Int
)

/** Sun → Sat: only white/red circles are drawn; counts are active dots from the baseline up. */
private val sampleWeekData = listOf(
    WeekDayDots(activityDots = 0, breakDots = 0),
    WeekDayDots(activityDots = 0, breakDots = 0),
    WeekDayDots(activityDots = 0, breakDots = 0),
    WeekDayDots(activityDots = 3, breakDots = 2),
    WeekDayDots(activityDots = 10, breakDots = 7),
    WeekDayDots(activityDots = 5, breakDots = 4),
    WeekDayDots(activityDots = 8, breakDots = 5)
)

/** Bottom dot sits on the baseline; each next dot touches the one below (centers 2×radius apart). */
private fun DrawScope.drawConnectedDotColumn(
    centerX: Float,
    activeDots: Int,
    color: Color,
    dotRadius: Float,
    chartBottom: Float
) {
    if (activeDots <= 0) return
    val count = activeDots.coerceAtMost(DOTS_PER_COLUMN)
    for (indexFromBottom in 1..count) {
        val y = chartBottom - dotRadius - (indexFromBottom - 1) * 2f * dotRadius
        drawCircle(color = color, radius = dotRadius, center = Offset(centerX, y))
    }
}

@Composable
private fun YAxisLabels(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
    ) {
        listOf("4h", "3h", "2h", "1h", "0h").forEach { label ->
            Text(
                text = label,
                color = PaperWhite,
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun XAxisLabels(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
    ) {
        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
            Text(
                text = day,
                color = PaperWhite,
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                textAlign = TextAlign.Center,
                modifier = Modifier.width(adp(40))
            )
        }
    }
}

@Composable
fun DashboardGraph(
    modifier: Modifier = Modifier
) {
    val graphHeight = adp(148)
    val yAxisWidth = adp(32)
    val plotHorizontalPadding = adp(4)
    val columnHalfGap = adp(7)
    val tickLength = adp(6)
    val lineStrokeWidth = adp(2)
    val maxDotRadiusCap = adp(8f)
    val canvasEndPadding = adp(6)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(graphHeight)
                    .padding(end = canvasEndPadding)
            ) {
                val chartLeft = plotHorizontalPadding.toPx()
                val chartRight = size.width - plotHorizontalPadding.toPx()
                val chartBottom = size.height
                val chartTop = 0f
                val chartHeight = chartBottom - chartTop

                val stackForSizing = DOTS_PER_COLUMN.coerceAtLeast(1)
                val dotRadiusPx = (chartHeight / (2f * stackForSizing))
                    .coerceAtMost(maxDotRadiusCap.toPx())

                val lineStroke = lineStrokeWidth.toPx()

                fun hourLineY(hour: Int): Float =
                    chartBottom - (hour / 4f) * chartHeight

                for (hour in 0..4) {
                    val y = hourLineY(hour)
                    drawLine(
                        color = GraphLineColor,
                        start = Offset(chartLeft, y),
                        end = Offset(chartRight, y),
                        strokeWidth = lineStroke
                    )
                }

                val daySlotWidth = (chartRight - chartLeft) / 7f
                for (day in 0 until 7) {
                    val centerX = chartLeft + daySlotWidth * (day + 0.5f)
                    drawLine(
                        color = GraphLineColor,
                        start = Offset(centerX, chartBottom),
                        end = Offset(centerX, chartBottom + tickLength.toPx()),
                        strokeWidth = lineStroke
                    )
                }

                val pairGapPx = columnHalfGap.toPx()
                sampleWeekData.forEachIndexed { day, data ->
                    val centerX = chartLeft + daySlotWidth * (day + 0.5f)
                    drawConnectedDotColumn(
                        centerX = centerX - pairGapPx,
                        activeDots = data.activityDots,
                        color = PaperWhite,
                        dotRadius = dotRadiusPx,
                        chartBottom = chartBottom
                    )
                    drawConnectedDotColumn(
                        centerX = centerX + pairGapPx,
                        activeDots = data.breakDots,
                        color = SignatureRed,
                        dotRadius = dotRadiusPx,
                        chartBottom = chartBottom
                    )
                }
            }

            YAxisLabels(
                modifier = Modifier
                    .width(yAxisWidth)
                    .height(graphHeight)
            )
        }

        XAxisLabels(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = yAxisWidth + adp(6), top = adp(10))
        )
    }
}

@Preview(
    name = "Dashboard Graph (1080×2392 width)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    device = PREVIEW_DEVICE_1080x2392
)
@Composable
private fun DashboardGraphPreview() {
    NothingPomodoroTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Black)
                .padding(horizontal = adp(16), vertical = adp(16)),
            color = Black
        ) {
            DashboardGraph()
        }
    }
}
