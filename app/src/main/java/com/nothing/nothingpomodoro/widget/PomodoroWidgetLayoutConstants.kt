package com.nothing.nothingpomodoro.widget

/**
 * Single place to tune the home-screen widget layout.
 * Edit these values to adjust pill size, typography, spacing, and colors in Android Studio previews.
 */
object PomodoroWidgetLayoutConstants {
    /** Launcher grid target: 1 column × 2 rows. */
    const val TARGET_CELL_WIDTH = 1
    const val TARGET_CELL_HEIGHT = 2

    /**
     * Nothing / AOSP 1×2 slot (dp) — Android 12+ grid: (73 × cells) − 16.
     * - Width 57 = one icon column (73 × 1 − 16).
     * - Height 130 = two rows (73 × 2 − 16), matches stacked app icons + gap.
     */
    const val WIDGET_SLOT_WIDTH_DP = 57f
    const val WIDGET_SLOT_HEIGHT_DP = 130f

    /** Supersample factor for crisp pill edges and dot-matrix timer on home screen. */
    const val BITMAP_RENDER_SCALE = 2f

    /** Pill fills the entire 1×2 slot (vertical stadium with semicircle ends). */
    const val PILL_WIDTH_DP = WIDGET_SLOT_WIDTH_DP
    const val PILL_HEIGHT_DP = WIDGET_SLOT_HEIGHT_DP

    /**
     * In-app [com.nothing.nothingpomodoro.FrontPageScreen] timer at design scale.
     * Each digit sits in a fixed [APP_TIMER_DIGIT_WIDTH_DP] cell; line height equals font size.
     */
    const val APP_TIMER_FONT_SP = 115f
    const val APP_TIMER_DIGIT_WIDTH_DP = 70f
    const val APP_TIMER_ROW_GAP_DP = 0f

    /**
     * Shrinks the front-page timer block inside the pill while keeping the same proportions.
     * Lower = smaller digits (try 0.70–0.85).
     */
    const val APP_TIMER_WIDGET_SIZE_FRACTION = 0.76f

    fun appTimerBlockWidthDp(): Float = APP_TIMER_DIGIT_WIDTH_DP * 2f

    fun appTimerBlockHeightDp(): Float = APP_TIMER_FONT_SP * 2f + APP_TIMER_ROW_GAP_DP

    /** Uniform scale so the front-page timer block fits inside the widget pill. */
    fun frontPageTimerScale(pillWidthDp: Float, pillHeightDp: Float): Float {
        val fitScale = minOf(
            pillWidthDp / appTimerBlockWidthDp(),
            pillHeightDp / appTimerBlockHeightDp()
        )
        return fitScale * APP_TIMER_WIDGET_SIZE_FRACTION
    }

    /** Matches [com.nothing.nothingpomodoro.FrontPageScreen] mode pill (131×57, corner 38). */
    const val APP_PILL_CORNER_DP = 38f
    const val APP_PILL_WIDTH_DP = 131f
    const val APP_PILL_HEIGHT_DP = 57f

    /** Stadium ends: semicircle radius is half the pill width (like standard launcher widgets). */
    fun pillCornerRadiusDp(pillWidthDp: Float, pillHeightDp: Float): Float {
        return minOf(pillWidthDp, pillHeightDp) / 2f
    }

    /** Semicircle cap radius = half the pill width (matches horizontal REC widget cap logic). */
    fun stadiumCapRadiusPx(pillWidthPx: Float, pillHeightPx: Float): Float {
        return minOf(pillWidthPx, pillHeightPx) / 2f
    }

    /** Colors (ARGB). */
    const val COLOR_RED = 0xFFD71921.toInt()
    const val COLOR_BACKGROUND = 0xFF252626.toInt()
    const val COLOR_WHITE = 0xFFFFFFFF.toInt()

    /** Max time between consecutive taps that count as one gesture. */
    const val TAP_GAP_MS = 600L

    /** Wait after a lone tap before play/pause (must exceed typical 2nd-tap arrival time). */
    const val TAP_FINALIZE_SINGLE_MS = 450L

    /** After tap 2, finalize uses [TAP_GAP_MS] so a 3rd tap can arrive before skip runs. */
    const val TAP_FINALIZE_MULTI_MS = TAP_GAP_MS

    /** Focus timer progress shown in the widget-picker preview asset (~⅓ elapsed). */
    const val WIDGET_PICKER_PREVIEW_PROGRESS_FRACTION = 1f / 3f
}
