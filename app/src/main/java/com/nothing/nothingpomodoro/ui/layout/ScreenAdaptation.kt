package com.nothing.nothingpomodoro.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/**
 * Reference layout: ~1080×2392 px at 420 dpi (20:9). UI authored at this size scales to other devices.
 */
const val DESIGN_WIDTH_DP = 411f
const val DESIGN_HEIGHT_DP = 911f

data class ScreenAdaptation(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val aspectRatio: Float,
    /** Scale dp/sp so content fits; shrinks on smaller/shorter screens, modest growth on larger ones. */
    val fitScale: Float,
    val widthScale: Float,
    val heightScale: Float
) {
    companion object {
        val Default = ScreenAdaptation(
            screenWidthDp = DESIGN_WIDTH_DP.toInt(),
            screenHeightDp = DESIGN_HEIGHT_DP.toInt(),
            aspectRatio = DESIGN_WIDTH_DP / DESIGN_HEIGHT_DP,
            fitScale = 1f,
            widthScale = 1f,
            heightScale = 1f
        )
    }
}

val LocalScreenAdaptation = staticCompositionLocalOf { ScreenAdaptation.Default }

@Composable
fun rememberScreenAdaptation(): ScreenAdaptation {
    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp
    val heightDp = config.screenHeightDp
    val widthScale = widthDp / DESIGN_WIDTH_DP
    val heightScale = heightDp / DESIGN_HEIGHT_DP
    val fitScale = min(widthScale, heightScale).coerceIn(0.72f, 1.18f)
    return ScreenAdaptation(
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
        aspectRatio = widthDp.toFloat() / heightDp.coerceAtLeast(1),
        fitScale = fitScale,
        widthScale = widthScale,
        heightScale = heightScale
    )
}

@Composable
fun ProvideScreenAdaptation(content: @Composable () -> Unit) {
    val adaptation = rememberScreenAdaptation()
    CompositionLocalProvider(LocalScreenAdaptation provides adaptation) {
        content()
    }
}

/** Adaptive dp from design spec (reference device). */
@Composable
fun adp(value: Int): Dp = (value * LocalScreenAdaptation.current.fitScale).dp

@Composable
fun adp(value: Float): Dp = (value * LocalScreenAdaptation.current.fitScale).dp

/** Adaptive sp from design spec (reference device). */
@Composable
fun asp(value: Int): TextUnit = (value * LocalScreenAdaptation.current.fitScale).sp

@Composable
fun asp(value: Float): TextUnit = (value * LocalScreenAdaptation.current.fitScale).sp
