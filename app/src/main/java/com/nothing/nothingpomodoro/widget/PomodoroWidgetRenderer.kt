package com.nothing.nothingpomodoro.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import com.nothing.nothingpomodoro.R
import kotlin.math.min
import kotlin.math.sqrt

internal object PomodoroWidgetRenderer {
    /** Binder / RemoteViews safe ceiling — oversized bitmaps cause "Can't load Widget". */
    private const val REMOTEVIEWS_BITMAP_BUDGET_BYTES = 380 * 1024

    fun buildRemoteViews(
        context: Context,
        model: PomodoroWidgetModel,
        appWidgetId: Int? = null,
        appWidgetManager: AppWidgetManager? = null
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pomodoro)
        val (slotWidthPx, slotHeightPx) = slotSizePx(context, appWidgetId, appWidgetManager)

        try {
            views.setImageViewBitmap(
                R.id.widget_pill,
                drawWidgetCompositeBitmap(
                    context = context,
                    slotWidthPx = slotWidthPx,
                    slotHeightPx = slotHeightPx,
                    model = model
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("PomodoroWidget", "Bitmap render failed", e)
        }
        views.setViewVisibility(R.id.widget_progress, android.view.View.GONE)
        views.setViewVisibility(R.id.widget_timer, android.view.View.GONE)
        bindTapIntent(context, views, appWidgetId ?: 0)
        return views
    }

    /** Minimal RemoteViews when the full bitmap path fails (keeps widget slot alive). */
    fun buildFallbackRemoteViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pomodoro)
        views.setViewVisibility(R.id.widget_progress, android.view.View.GONE)
        views.setViewVisibility(R.id.widget_timer, android.view.View.GONE)
        return views
    }

    /** Debug / Android Studio preview helper. */
    internal fun createPreviewRemoteViews(context: Context, model: PomodoroWidgetModel): RemoteViews {
        return buildRemoteViews(context, model)
    }

    /** Renders the picker-preview bitmap (dot-matrix timer + ~⅓ focus progress). */
    fun renderPickerPreviewBitmap(context: Context): Bitmap {
        val widthPx = dp(context, PomodoroWidgetLayoutConstants.WIDGET_SLOT_WIDTH_DP)
        val heightPx = dp(context, PomodoroWidgetLayoutConstants.WIDGET_SLOT_HEIGHT_DP)
        return drawWidgetCompositeBitmap(
            context = context,
            slotWidthPx = widthPx,
            slotHeightPx = heightPx,
            model = PomodoroWidgetPickerPreviewModel.pickerPreview
        )
    }

    private fun slotSizePx(
        context: Context,
        appWidgetId: Int?,
        appWidgetManager: AppWidgetManager?
    ): Pair<Int, Int> {
        val fallbackWidthPx = dp(context, PomodoroWidgetLayoutConstants.WIDGET_SLOT_WIDTH_DP)
        val fallbackHeightPx = dp(context, PomodoroWidgetLayoutConstants.WIDGET_SLOT_HEIGHT_DP)

        if (appWidgetId == null || appWidgetManager == null) {
            return fallbackWidthPx to fallbackHeightPx
        }

        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val slotWidthDp = optionSizeDp(
            options,
            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
        )
        val slotHeightDp = optionSizeDp(
            options,
            AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
            AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
        )

        if (slotWidthDp <= 0 || slotHeightDp <= 0) {
            return fallbackWidthPx to fallbackHeightPx
        }

        return dp(context, slotWidthDp.toFloat()) to dp(context, slotHeightDp.toFloat())
    }

    /** Use the largest reported dp size so the bitmap matches the allocated launcher slot. */
    private fun optionSizeDp(
        options: android.os.Bundle,
        minKey: String,
        maxKey: String
    ): Int {
        val min = options.getInt(minKey, 0)
        val max = options.getInt(maxKey, 0)
        return maxOf(min, max)
    }

    private fun bindTapIntent(context: Context, views: RemoteViews, appWidgetId: Int) {
        val tapIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            Intent(context, PomodoroWidgetReceiver::class.java).apply {
                action = PomodoroWidgetReceiver.ACTION_WIDGET_TAP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, tapIntent)
    }

    private fun drawWidgetCompositeBitmap(
        context: Context,
        slotWidthPx: Int,
        slotHeightPx: Int,
        model: PomodoroWidgetModel
    ): Bitmap {
        val (drawWidthPx, drawHeightPx) = bitmapDrawSizePx(slotWidthPx, slotHeightPx)
        val renderScale = effectiveRenderScale(drawWidthPx, drawHeightPx)
        val hiWidthPx = (drawWidthPx * renderScale).toInt().coerceAtLeast(1)
        val hiHeightPx = (drawHeightPx * renderScale).toInt().coerceAtLeast(1)

        val hiBitmap = Bitmap.createBitmap(hiWidthPx, hiHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(hiBitmap)
        canvas.scale(renderScale, renderScale)

        val pillPath = verticalStadiumPath(drawWidthPx.toFloat(), drawHeightPx.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            isDither = true
            isFilterBitmap = true
        }

        paint.color = model.pillColor
        canvas.drawPath(pillPath, paint)

        if (model.showProgress) {
            val fillHeight = (drawHeightPx * model.progressFraction).coerceIn(0f, drawHeightPx.toFloat())
            if (fillHeight > 0f) {
                paint.color = model.progressFillColor
                canvas.save()
                canvas.clipPath(pillPath)
                if (model.progressFillFromTop) {
                    canvas.drawRect(0f, 0f, drawWidthPx.toFloat(), fillHeight, paint)
                } else {
                    canvas.drawRect(
                        0f,
                        drawHeightPx - fillHeight,
                        drawWidthPx.toFloat(),
                        drawHeightPx.toFloat(),
                        paint
                    )
                }
                canvas.restore()
            }
        }

        drawVerticalTimer(
            canvas = canvas,
            context = context,
            minutes = model.minutes,
            seconds = model.seconds,
            pillWidthPx = drawWidthPx,
            pillHeightPx = drawHeightPx
        )

        val output = if (hiWidthPx == drawWidthPx && hiHeightPx == drawHeightPx) {
            hiBitmap
        } else {
            Bitmap.createScaledBitmap(hiBitmap, drawWidthPx, drawHeightPx, true).also {
                hiBitmap.recycle()
            }
        }

        return compressToRemoteViewsBudget(output)
    }

    /**
     * Caps bitmap pixel dimensions to fit [REMOTEVIEWS_BITMAP_BUDGET_BYTES].
     * [fitXY] on the ImageView upscales to the launcher slot — keeps the widget loadable on high-DPI devices.
     */
    private fun bitmapDrawSizePx(slotWidthPx: Int, slotHeightPx: Int): Pair<Int, Int> {
        val pixels = slotWidthPx.toLong() * slotHeightPx
        if (pixels <= 0L) return 1 to 1

        val maxPixels = REMOTEVIEWS_BITMAP_BUDGET_BYTES / 4
        if (pixels * 4 <= REMOTEVIEWS_BITMAP_BUDGET_BYTES) {
            return slotWidthPx to slotHeightPx
        }

        val scale = sqrt(maxPixels / pixels.toDouble()).toFloat() * 0.95f
        return ((slotWidthPx * scale).toInt().coerceAtLeast(1)) to
            ((slotHeightPx * scale).toInt().coerceAtLeast(1))
    }

    private fun compressToRemoteViewsBudget(bitmap: Bitmap): Bitmap {
        if (bitmap.byteCount <= REMOTEVIEWS_BITMAP_BUDGET_BYTES) return bitmap

        val scale = sqrt(
            REMOTEVIEWS_BITMAP_BUDGET_BYTES.toDouble() / bitmap.byteCount.toDouble()
        ).toFloat() * 0.95f
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val compressed = Bitmap.createScaledBitmap(bitmap, width, height, true)
        if (compressed !== bitmap) {
            bitmap.recycle()
        }
        return compressed
    }

    /**
     * Picks the highest supersample factor that fits RemoteViews bitmap limits.
     * A fixed 3× bitmap on high-DPI devices exceeds the Binder parcel cap and breaks the widget.
     */
    private fun effectiveRenderScale(
        pillWidthPx: Int,
        pillHeightPx: Int
    ): Float {
        val widgetBudget = REMOTEVIEWS_BITMAP_BUDGET_BYTES
        val pixels = pillWidthPx.toLong() * pillHeightPx
        if (pixels <= 0L) return 1f

        val maxScale = sqrt(widgetBudget / (4.0 * pixels)).toFloat()
        return min(PomodoroWidgetLayoutConstants.BITMAP_RENDER_SCALE, maxScale).coerceAtLeast(1f)
    }

    /**
     * Vertical stadium with true semicircle caps (same rule as horizontal REC: radius = half the short side).
     * Uses [Path.addRoundRect] so top/bottom arcs stay perfectly circular when scaled uniformly.
     */
    private fun verticalStadiumPath(width: Float, height: Float): Path {
        val capRadius = PomodoroWidgetLayoutConstants.stadiumCapRadiusPx(width, height)
        return Path().apply {
            addRoundRect(
                RectF(0f, 0f, width, height),
                capRadius,
                capRadius,
                Path.Direction.CW
            )
        }
    }

    /**
     * Front-page timer layout scaled uniformly to fit the widget pill
     * ([FrontPageScreen]: 115sp font, 70dp digit cells, 0dp row gap).
     */
    private fun drawVerticalTimer(
        canvas: Canvas,
        context: Context,
        minutes: Int,
        seconds: Int,
        pillWidthPx: Int,
        pillHeightPx: Int
    ) {
        val ref = PomodoroWidgetLayoutConstants
        val density = context.resources.displayMetrics.density
        val pillWidthDp = pillWidthPx / density
        val pillHeightDp = pillHeightPx / density
        val scale = ref.frontPageTimerScale(pillWidthDp, pillHeightDp)

        val fontSp = ref.APP_TIMER_FONT_SP * scale
        val timerPaint = timerPaintSp(context, fontSp)
        val digitWidthPx = dp(context, ref.APP_TIMER_DIGIT_WIDTH_DP * scale)
        val rowGapPx = dp(context, ref.APP_TIMER_ROW_GAP_DP * scale)
        val lineHeightPx = sp(context, fontSp)
        val stackHeight = lineHeightPx * 2 + rowGapPx
        val centerX = pillWidthPx / 2f
        var yTop = ((pillHeightPx - stackHeight) / 2f).coerceAtLeast(0f)

        drawDigitRowInLineBox(
            canvas = canvas,
            paint = timerPaint,
            text = minutes.toString().padStart(2, '0'),
            digitWidthPx = digitWidthPx,
            centerX = centerX,
            lineTop = yTop,
            lineHeightPx = lineHeightPx
        )
        yTop += lineHeightPx + rowGapPx
        drawDigitRowInLineBox(
            canvas = canvas,
            paint = timerPaint,
            text = seconds.toString().padStart(2, '0'),
            digitWidthPx = digitWidthPx,
            centerX = centerX,
            lineTop = yTop,
            lineHeightPx = lineHeightPx
        )
    }

    private fun timerPaintSp(context: Context, sp: Float): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = widgetTypeface(context)
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                sp,
                context.resources.displayMetrics
            )
            color = PomodoroWidgetLayoutConstants.COLOR_WHITE
            textAlign = Paint.Align.CENTER
        }
    }

    private fun widgetTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.ndot_55)
            ?: Typeface.DEFAULT_BOLD
    }

    private fun drawDigitRowInLineBox(
        canvas: Canvas,
        paint: TextPaint,
        text: String,
        digitWidthPx: Int,
        centerX: Float,
        lineTop: Float,
        lineHeightPx: Int
    ) {
        val bounds = Rect()
        paint.getTextBounds("0", 0, 1, bounds)
        val glyphHeight = bounds.height().toFloat()
        val baseline = lineTop + (lineHeightPx - glyphHeight) / 2f + bounds.height()

        val totalWidth = digitWidthPx * text.length
        var x = centerX - totalWidth / 2f + digitWidthPx / 2f
        text.forEach { digit ->
            canvas.drawText(digit.toString(), x, baseline, paint)
            x += digitWidthPx
        }
    }

    private fun sp(context: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            value,
            context.resources.displayMetrics
        ).toInt().coerceAtLeast(1)
    }

    private fun dp(context: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        ).toInt().coerceAtLeast(1)
    }
}
