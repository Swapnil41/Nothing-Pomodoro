package com.nothing.nothingpomodoro.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.PathParser
import com.nothing.nothingpomodoro.MainActivity
import com.nothing.nothingpomodoro.R
import kotlin.math.ceil

internal object TimerNotificationRenderer {
    private const val DOT_COUNT = 35
    private const val RED = 0xFFD71921.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val MUTED = 0xFFCFCFCF.toInt()
    private const val THUMB_RING = 0xFF9C9C9C.toInt()
    private const val THUMB_FILL = 0xFF980000.toInt()
    private const val RING_OVER_DOT = 25.5f / 14.5f

    private const val PLAY_X = 600.447f
    private const val PLAY_Y = 367.684f
    private const val PLAY_W = 120.089f
    private const val PLAY_H = 117.035f
    private const val PLAY_RX = 25f
    private const val PLAY_TRI =
        "M690.487 417.008C692.309 417.942 693.833 419.337 694.895 421.042C695.958 422.747 696.519 424.699 696.519 426.689C696.519 428.678 695.958 430.63 694.895 432.335C693.833 434.041 692.309 435.435 690.487 436.369L641.899 461.849C634.075 465.956 624.465 460.617 624.465 452.172V401.209C624.465 392.761 634.075 387.425 641.899 391.524L690.487 417.008Z"

    private const val SKIP_1 =
        "M808.864 436.898C812.261 434.986 812.261 430.094 808.864 428.183L772.272 407.594C768.939 405.718 764.82 408.127 764.82 411.951V453.129C764.82 456.954 768.939 459.362 772.272 457.487L808.864 436.898Z"
    private const val SKIP_2 =
        "M833.882 436.898C837.28 434.986 837.28 430.094 833.882 428.183L797.29 407.594C793.957 405.718 789.838 408.127 789.838 411.951V453.129C789.838 456.954 793.957 459.362 797.29 457.487L833.882 436.898Z"
    private val SKIP_BOUNDS = RectF(764.82f, 407.594f, 837.28f, 457.487f)

    private const val RESTART =
        "M513.321 461.042C516.751 462.369 520.42 463.034 524.118 462.999C527.816 462.964 531.47 462.229 534.873 460.837C538.275 459.445 541.359 457.423 543.948 454.886C546.537 452.35 548.58 449.348 549.962 446.052C552.751 439.397 552.675 431.949 549.749 425.348C546.823 418.747 541.287 413.533 534.359 410.853M534.359 425.842V409H551.89M501.505 452.25V452.217M520.334 409.202V409.168M506.869 414.49V414.457M497.999 425.505V425.471M496 439.316V439.282"
    private const val RESTART_STROKE = 9f
    private val RESTART_BOUNDS = RectF(491.5f, 404.5f, 557.25f, 467.54f)

    private val hourglassWhite = arrayOf(
        1186.62f to 135.847f, 1191.49f to 127.633f, 1181.75f to 127.633f,
        1201.23f to 127.633f, 1210.97f to 127.633f, 1220.72f to 127.633f,
        1191.49f to 144.061f, 1196.36f to 152.274f, 1206.10f to 152.274f,
        1201.23f to 144.061f, 1210.97f to 144.061f, 1196.36f to 135.847f,
        1206.10f to 135.847f, 1215.85f to 135.847f
    )
    private val hourglassRed = arrayOf(
        1220.72f to 186.409f, 1210.97f to 186.409f, 1201.23f to 186.409f,
        1191.49f to 186.409f, 1181.75f to 186.409f, 1206.10f to 161.769f,
        1196.36f to 161.769f, 1210.97f to 169.982f, 1201.23f to 169.982f,
        1191.49f to 169.982f, 1215.85f to 178.196f, 1206.10f to 178.196f,
        1196.36f to 178.196f, 1186.62f to 178.196f
    )
    private const val HOURGLASS_RX = 4.87103f
    private const val HOURGLASS_RY = 4.74712f
    private val HOURGLASS_BOUNDS = RectF(1176.88f, 122.88f, 1225.59f, 191.16f)

    @Volatile private var cachedDensity = 0f
    @Volatile private var cachedHourglass: Bitmap? = null
    @Volatile private var cachedRestart: Bitmap? = null
    @Volatile private var cachedSkip: Bitmap? = null
    @Volatile private var cachedPlay: Bitmap? = null
    @Volatile private var cachedPause: Bitmap? = null
    private val typefaceLock = Any()
    private val typefaceCache = mutableMapOf<Int, Typeface>()

    fun buildNotification(context: Context, model: TimerNotificationModel): Notification {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val expanded = RemoteViews(context.packageName, R.layout.notification_timer)
        val compact = RemoteViews(context.packageName, R.layout.notification_timer_compact)
        bindExpanded(context, expanded, model)
        bindCompact(context, compact, model)

        val builder = NotificationCompat.Builder(context, TimerNotificationPublisher.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentIntent(openApp)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOngoing(model.running)
            .setAutoCancel(!model.running)
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .setCustomHeadsUpContentView(compact)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (!model.running) {
            builder.setDeleteIntent(
                actionPending(context, TimerNotificationReceiver.ACTION_DISMISS, 4)
            )
        }
        return builder.build()
    }

    private fun bindExpanded(context: Context, views: RemoteViews, model: TimerNotificationModel) {
        ensureCache(context)
        val nameMax = contentWidth(context) * 0.78f
        views.setImageViewBitmap(
            R.id.notif_activity_name,
            drawLabel(context, model.activityName, 16f, WHITE, nameMax)
        )
        views.setImageViewBitmap(
            R.id.notif_mode,
            drawLabel(context, model.modeLabel, 14f, MUTED)
        )
        if (model.sessionLabel.isNullOrBlank()) {
            views.setViewVisibility(R.id.notif_session, android.view.View.GONE)
        } else {
            views.setViewVisibility(R.id.notif_session, android.view.View.VISIBLE)
            views.setImageViewBitmap(
                R.id.notif_session,
                drawLabel(context, model.sessionLabel, 14f, MUTED)
            )
        }
        views.setImageViewBitmap(
            R.id.notif_remaining,
            drawLabel(context, formatMmSs(model.remainingSeconds), 13f, WHITE)
        )
        views.setImageViewBitmap(
            R.id.notif_total,
            drawLabel(context, formatMmSs(model.totalSeconds), 13f, WHITE)
        )
        views.setImageViewBitmap(R.id.notif_progress, drawProgress(context, model))
        views.setImageViewBitmap(R.id.notif_hourglass, cachedHourglass!!)
        views.setImageViewBitmap(R.id.notif_play_pause, if (model.running) cachedPause!! else cachedPlay!!)
        views.setImageViewBitmap(R.id.notif_restart, cachedRestart!!)
        views.setImageViewBitmap(R.id.notif_skip, cachedSkip!!)
        views.setOnClickPendingIntent(
            R.id.notif_play_pause,
            actionPending(context, TimerNotificationReceiver.ACTION_PLAY_PAUSE, 1)
        )
        views.setOnClickPendingIntent(
            R.id.notif_restart,
            actionPending(context, TimerNotificationReceiver.ACTION_RESTART, 2)
        )
        views.setOnClickPendingIntent(
            R.id.notif_skip,
            actionPending(context, TimerNotificationReceiver.ACTION_SKIP, 3)
        )
    }

    private fun bindCompact(context: Context, views: RemoteViews, model: TimerNotificationModel) {
        ensureCache(context)
        views.setImageViewBitmap(
            R.id.notif_compact_name,
            drawLabel(context, model.activityName, 16f, WHITE)
        )
        views.setImageViewBitmap(
            R.id.notif_compact_time,
            drawLabel(
                context,
                "${model.modeLabel}  ${formatMmSs(model.remainingSeconds)}",
                13f,
                MUTED
            )
        )
        views.setImageViewBitmap(
            R.id.notif_compact_play,
            if (model.running) cachedPause!! else cachedPlay!!
        )
        views.setOnClickPendingIntent(
            R.id.notif_compact_play,
            actionPending(context, TimerNotificationReceiver.ACTION_PLAY_PAUSE, 1)
        )
    }

    private fun actionPending(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, TimerNotificationReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatMmSs(total: Int): String {
        val safe = total.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }

    private fun ensureCache(context: Context) {
        val density = context.resources.displayMetrics.density
        if (cachedDensity == density && cachedHourglass != null) return
        cachedDensity = density
        cachedHourglass = drawHourglass(context)
        cachedRestart = drawRestart(context)
        cachedSkip = drawSkip(context)
        cachedPlay = drawPlayPause(context, running = false)
        cachedPause = drawPlayPause(context, running = true)
    }

    private fun drawProgress(context: Context, model: TimerNotificationModel): Bitmap {
        val density = context.resources.displayMetrics.density
        val width = contentWidth(context)
        val step = width / 35.76f
        val dotR = step / 2f
        val ringR = dotR * RING_OVER_DOT
        val pad = ringR
        val height = (ringR * 2f + 6f * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cy = height / 2f
        val total = model.totalSeconds.coerceAtLeast(1)
        val elapsed = (total - model.remainingSeconds).coerceIn(0, total)
        val thumbIndex = ((elapsed.toFloat() / total) * (DOT_COUNT - 1))
            .toInt()
            .coerceIn(0, DOT_COUNT - 1)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until DOT_COUNT) {
            if (i == thumbIndex) continue
            val x = pad + step * i
            paint.color = if (i < thumbIndex) RED else WHITE
            canvas.drawCircle(x, cy, dotR, paint)
        }
        val thumbX = pad + step * thumbIndex
        paint.color = THUMB_RING
        canvas.drawCircle(thumbX, cy, ringR, paint)
        paint.color = THUMB_FILL
        canvas.drawCircle(thumbX, cy, dotR, paint)
        return bitmap
    }

    private fun drawHourglass(context: Context): Bitmap {
        val size = px(context, 24f) * 2
        val width = size
        val height = size
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val src = HOURGLASS_BOUNDS
        val scale = minOf(width / src.width(), height / src.height())
        val ox = (width - src.width() * scale) / 2f - src.left * scale
        val oy = (height - src.height() * scale) / 2f - src.top * scale
        val rx = HOURGLASS_RX * scale
        val ry = HOURGLASS_RY * scale
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun dots(points: Array<Pair<Float, Float>>, color: Int) {
            paint.color = color
            for ((x, y) in points) {
                canvas.drawOval(
                    ox + x * scale - rx,
                    oy + y * scale - ry,
                    ox + x * scale + rx,
                    oy + y * scale + ry,
                    paint
                )
            }
        }
        dots(hourglassWhite, WHITE)
        dots(hourglassRed, RED)
        return bitmap
    }

    private fun drawPlayPause(context: Context, running: Boolean): Bitmap {
        val width = px(context, 40f) * 2
        val height = (width * PLAY_H / PLAY_W).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED }
        val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = if (running) minOf(width, height) / 2f else PLAY_RX / PLAY_W * width
        canvas.drawRoundRect(dst, radius, radius, paint)
        paint.color = WHITE
        if (running) {
            val icon = minOf(width, height) * 0.50f
            val cx = width / 2f
            val cy = height / 2f
            val barW = icon * 0.28f
            val gap = icon * 0.18f
            val left = cx - (barW * 2f + gap) / 2f
            val top = cy - icon / 2f
            val bottom = cy + icon / 2f
            val cr = icon * 0.15f
            canvas.drawRoundRect(left, top, left + barW, bottom, cr, cr, paint)
            canvas.drawRoundRect(left + barW + gap, top, left + barW * 2 + gap, bottom, cr, cr, paint)
        } else {
            drawSvgFill(
                canvas,
                PLAY_TRI,
                RectF(PLAY_X, PLAY_Y, PLAY_X + PLAY_W, PLAY_Y + PLAY_H),
                dst,
                paint
            )
        }
        return bitmap
    }

    private fun drawRestart(context: Context): Bitmap {
        val width = px(context, 20f) * 2
        val height = (width * RESTART_BOUNDS.height() / RESTART_BOUNDS.width()).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = RED
            style = Paint.Style.STROKE
            strokeWidth = RESTART_STROKE / RESTART_BOUNDS.width() * width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        drawSvgStroke(
            canvas,
            RESTART,
            RESTART_BOUNDS,
            RectF(0f, 0f, width.toFloat(), height.toFloat()),
            paint
        )
        return bitmap
    }

    private fun drawSkip(context: Context): Bitmap {
        val width = px(context, 24f) * 2
        val height = (width * SKIP_BOUNDS.height() / SKIP_BOUNDS.width()).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED }
        val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
        drawSvgFill(canvas, SKIP_1, SKIP_BOUNDS, dst, paint)
        drawSvgFill(canvas, SKIP_2, SKIP_BOUNDS, dst, paint)
        return bitmap
    }

    private fun drawSvgFill(
        canvas: Canvas,
        data: String,
        src: RectF,
        dst: RectF,
        paint: Paint
    ) {
        val path = PathParser.createPathFromPathData(data) ?: return
        path.transform(matrix(src, dst))
        val old = paint.style
        paint.style = Paint.Style.FILL
        canvas.drawPath(path, paint)
        paint.style = old
    }

    private fun drawSvgStroke(
        canvas: Canvas,
        data: String,
        src: RectF,
        dst: RectF,
        paint: Paint
    ) {
        val path = PathParser.createPathFromPathData(data) ?: return
        path.transform(matrix(src, dst))
        canvas.drawPath(path, paint)
    }

    private fun matrix(src: RectF, dst: RectF): Matrix =
        Matrix().apply { setRectToRect(src, dst, Matrix.ScaleToFit.FILL) }

    private fun drawLabel(
        context: Context,
        text: String,
        sp: Float,
        color: Int,
        maxWidthPx: Float = Float.MAX_VALUE
    ): Bitmap {
        val paint = labelPaint(context, sp, color)
        val shown = if (maxWidthPx < Float.MAX_VALUE) {
            TextUtils.ellipsize(text, paint, maxWidthPx, TextUtils.TruncateAt.END).toString()
        } else {
            text
        }
        if (shown.isEmpty()) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
        val fm = paint.fontMetrics
        val padX = ceil(dp(context, 1f))
        val width = (ceil(paint.measureText(shown)) + padX * 2f).toInt().coerceAtLeast(1)
        val height = ceil(fm.descent - fm.ascent).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(shown, padX, -fm.ascent, paint)
        return bitmap
    }

    private fun labelPaint(context: Context, sp: Float, color: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = appTypeface(context, R.font.ntype82_regular)
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                sp,
                context.resources.displayMetrics
            )
            this.color = color
            density = context.resources.displayMetrics.density
        }
    }

    private fun appTypeface(context: Context, font: Int): Typeface {
        return synchronized(typefaceLock) {
            typefaceCache.getOrPut(font) {
                ResourcesCompat.getFont(context.applicationContext, font) ?: Typeface.DEFAULT
            }
        }
    }

    private fun contentWidth(context: Context): Int =
        (context.resources.displayMetrics.widthPixels - dp(context, 56f))
            .toInt()
            .coerceAtLeast(280)

    private fun px(context: Context, dp: Float): Int =
        ceil(dp(context, dp)).toInt().coerceAtLeast(1)

    private fun dp(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density
}
