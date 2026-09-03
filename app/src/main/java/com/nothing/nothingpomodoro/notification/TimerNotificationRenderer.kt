package com.nothing.nothingpomodoro.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.PathParser
import com.nothing.nothingpomodoro.MainActivity
import com.nothing.nothingpomodoro.R
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

internal object TimerNotificationRenderer {
    private const val RED = 0xFFD71921.toInt()
    private const val TEXT_DARK = 0xFFFFFFFF.toInt()
    private const val TEXT_LIGHT = 0xFF000000.toInt()

    private const val SKIP_1 =
        "M1178.61 341.05C1182.01 339.138 1182.01 334.246 1178.61 332.335L1117.26 297.811C1113.92 295.936 1109.8 298.344 1109.8 302.169V371.216C1109.8 375.04 1113.92 377.449 1117.26 375.573L1178.61 341.05Z"
    private const val SKIP_2 =
        "M1215.6 341.05C1218.99 339.138 1218.99 334.246 1215.6 332.335L1154.24 297.811C1150.9 295.936 1146.79 298.344 1146.79 302.169V371.216C1146.79 375.04 1150.9 377.449 1154.24 375.573L1215.6 341.05Z"
    private val SKIP_BOUNDS = RectF(1109.8f, 297.811f, 1218.99f, 377.449f)

    private const val RESTART =
        "M695.672 373.099C700.757 375.065 706.194 376.05 711.675 375.998C717.156 375.946 722.572 374.858 727.615 372.796C732.658 370.734 737.228 367.738 741.066 363.98C744.903 360.222 747.931 355.775 749.979 350.892C754.114 341.032 754 329.999 749.663 320.219C745.326 310.44 737.121 302.715 726.853 298.745M726.853 320.951V296H752.837M678.159 360.074V360.025M706.066 296.299V296.25M686.11 304.134V304.084M672.962 320.452V320.402M670 340.912V340.862"
    private const val RESTART_STROKE = 10f
    private val RESTART_BOUNDS = RectF(670f, 296f, 752.837f, 376.05f)

    private val SKIP_ASPECT_RATIO = SKIP_BOUNDS.width() / SKIP_BOUNDS.height()
    /** Front page control sizes: restart 36, play/pause 57, skip 30. */
    private const val FRONT_RESTART_TO_PLAY = 36f / 57f
    private const val FRONT_SKIP_TO_PLAY = 30f / 57f
    private const val EXPANDED_PLAY_WIDTH_DP = 44f
    private const val EXPANDED_PLAY_HEIGHT_DP = 43f
    private const val EXPANDED_RESTART_SIZE_DP = EXPANDED_PLAY_HEIGHT_DP * FRONT_RESTART_TO_PLAY
    private const val EXPANDED_SKIP_HEIGHT_DP = EXPANDED_PLAY_HEIGHT_DP * FRONT_SKIP_TO_PLAY
    private const val COMPACT_PLAY_SIZE_DP = 32f
    private const val COMPACT_RESTART_SIZE_DP = COMPACT_PLAY_SIZE_DP * FRONT_RESTART_TO_PLAY
    private const val COMPACT_SKIP_HEIGHT_DP = COMPACT_PLAY_SIZE_DP * FRONT_SKIP_TO_PLAY
    private val TIMER_SLOT_SAMPLES = arrayOf(
        "88:88",
        "00:00",
        "05:58",
        "19:59",
        "44:47",
        "08:08",
        "51:15"
    )
    private const val COMPACT_TIMER_PADDING_DP = 1f
    private const val LABEL_H_PAD_DP = 1f
    private const val LABEL_INK_GAP_DP = 8f
    private const val TIMER_SLOT_V_EXTRA_DP = 1f
    private const val EXPANDED_PLAY_ALIGN_OFFSET_DP = 8f
    private const val TIMER_GLYPHS = "0123456789:"

    private data class TimerSlotMetrics(
        val widthPx: Int,
        val heightPx: Int,
        val textX: Float,
        val baselineY: Float,
        val inkTopFromTop: Float,
        val inkBottomFromTop: Float,
        val inkCenterFromTop: Float,
        val inkLeftFromLeft: Float,
        val sp: Float
    )

    private data class LabelBitmap(
        val bitmap: Bitmap,
        val inkTop: Float,
        val inkBottom: Float,
        val inkLeft: Float
    )

    @Volatile private var cachedDensity = 0f
    @Volatile private var cachedTimerSlotDensity = 0f
    @Volatile private var cachedExpandedTimerSlot: TimerSlotMetrics? = null
    @Volatile private var cachedCompactTimerSlot: TimerSlotMetrics? = null
    @Volatile private var cachedRestart: Bitmap? = null
    @Volatile private var cachedSkip: Bitmap? = null
    @Volatile private var cachedPlay: Bitmap? = null
    @Volatile private var cachedPause: Bitmap? = null
    @Volatile private var cachedCompactRestart: Bitmap? = null
    @Volatile private var cachedCompactSkip: Bitmap? = null
    @Volatile private var cachedCompactPlay: Bitmap? = null
    @Volatile private var cachedCompactPause: Bitmap? = null
    @Volatile private var expandedShellCache: ExpandedShellCache? = null
    @Volatile private var compactTimerCache: CompactTimerCache? = null
    private val typefaceLock = Any()
    private val typefaceCache = mutableMapOf<Int, Typeface>()

    private data class ExpandedShellCache(
        val key: String,
        val activity: Bitmap,
        val timer: Bitmap,
        val mode: Bitmap,
        val session: Bitmap?,
        val sessionVisible: Boolean,
        val timerPadStart: Int,
        val timerPadTop: Int,
        val anchorPaddingTopPx: Int
    )

    private data class CompactTimerCache(
        val key: String,
        val timer: Bitmap
    )

    private fun assembleNotification(
        context: Context,
        model: TimerNotificationModel,
        expanded: RemoteViews,
        compact: RemoteViews
    ): Notification {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, TimerNotificationPublisher.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(formatMmSs(model.remainingSeconds))
            .setContentText(notificationSummary(model))
            .setContentIntent(openApp)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOngoing(model.running)
            .setAutoCancel(false)
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .setCustomHeadsUpContentView(compact)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (model.running && Build.VERSION.SDK_INT >= 31) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }

        if (!model.running) {
            builder.setDeleteIntent(
                actionPending(context, TimerNotificationReceiver.ACTION_DISMISS, 4)
            )
        }
        return builder.build()
    }

    fun buildNotification(
        context: Context,
        model: TimerNotificationModel
    ): Notification {
        val expanded = RemoteViews(context.packageName, R.layout.notification_timer)
        val compact = RemoteViews(context.packageName, R.layout.notification_timer_compact)
        bindExpanded(context, expanded, model)
        bindCompact(context, compact, model)
        return assembleNotification(context, model, expanded, compact)
    }

    /** Binds sample [model] data onto a layout for Android Studio / debug previews. */
    internal fun createPreviewRemoteViews(
        context: Context,
        model: TimerNotificationModel,
        expanded: Boolean
    ): RemoteViews {
        val layoutId = if (expanded) R.layout.notification_timer else R.layout.notification_timer_compact
        val views = RemoteViews(context.packageName, layoutId)
        if (expanded) {
            bindExpanded(context, views, model)
        } else {
            bindCompact(context, views, model)
        }
        return views
    }

    private fun bindExpanded(
        context: Context,
        views: RemoteViews,
        model: TimerNotificationModel
    ) {
        ensureControlCache(context)
        val shell = expandedShell(context, model, refresh = true)
        views.setViewPadding(R.id.notif_align_anchor, 0, shell.anchorPaddingTopPx, 0, 0)
        views.setTextViewText(R.id.notif_align_anchor, " ")
        views.setViewPadding(R.id.notif_remaining, shell.timerPadStart, shell.timerPadTop, 0, 0)
        views.setViewPadding(R.id.notif_mode, 0, 0, 0, 0)
        views.setImageViewBitmap(R.id.notif_activity_name, shell.activity)
        views.setImageViewBitmap(R.id.notif_remaining, shell.timer)
        views.setImageViewBitmap(R.id.notif_mode, shell.mode)
        if (shell.sessionVisible) {
            views.setViewVisibility(R.id.notif_session, android.view.View.VISIBLE)
            views.setImageViewBitmap(R.id.notif_session, shell.session!!)
        } else {
            views.setViewVisibility(R.id.notif_session, android.view.View.GONE)
        }
        bindControlIntents(context, views, model, expanded = true)
    }

    private fun expandedShell(
        context: Context,
        model: TimerNotificationModel,
        refresh: Boolean
    ): ExpandedShellCache {
        val key = expandedShellKey(context, model)
        val cached = expandedShellCache
        if (!refresh && cached?.key == key) return cached

        val textColor = textColor(context)
        val nameMax = contentWidth(context) * 0.55f
        val activity = drawLabelBitmap(context, model.activityName, 14f, textColor, nameMax)
        ensureTimerSlotCache(context)
        val timerSlot = cachedExpandedTimerSlot!!
        val timerBitmap = drawTimerLabel(
            context,
            formatMmSs(model.remainingSeconds),
            textColor,
            expanded = true
        )
        val mode = drawLabelBitmap(context, model.modeLabel, 14f, textColor)
        val activityHeight = activity.bitmap.height.toFloat()
        val modeGapPx = dp(context, LABEL_INK_GAP_DP)
        val timerToModeGapPx =
            modeGapPx +
                (timerSlot.heightPx - timerSlot.inkBottomFromTop) +
                mode.inkTop
        val timerPadTop = (
            activity.inkBottom + timerToModeGapPx - timerSlot.inkTopFromTop - activityHeight
            ).toInt().coerceAtLeast(0)
        val timerPadStart = (
            activity.inkLeft - timerSlot.inkLeftFromLeft
            ).toInt().coerceAtLeast(0)
        val playHeightPx = px(context, EXPANDED_PLAY_HEIGHT_DP).toFloat()
        val playOffsetPx = dp(context, EXPANDED_PLAY_ALIGN_OFFSET_DP)
        val timerCenterFromTop =
            activityHeight + timerPadTop + timerSlot.inkCenterFromTop
        val restartTopPx = (
            timerCenterFromTop -
                playHeightPx / 2f +
                playOffsetPx
            ).toInt()
        val anchorLinePx = ceil(
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                1f,
                context.resources.displayMetrics
            )
        ).toInt().coerceAtLeast(1)
        val anchorPaddingTopPx = (restartTopPx - anchorLinePx).coerceAtLeast(0)
        val sessionVisible = !model.sessionLabel.isNullOrBlank()
        val sessionBitmap = if (sessionVisible) {
            drawLabelBitmap(context, model.sessionLabel!!, 14f, textColor).bitmap
        } else {
            null
        }

        return ExpandedShellCache(
            key = key,
            activity = activity.bitmap,
            timer = timerBitmap,
            mode = mode.bitmap,
            session = sessionBitmap,
            sessionVisible = sessionVisible,
            timerPadStart = timerPadStart,
            timerPadTop = timerPadTop,
            anchorPaddingTopPx = anchorPaddingTopPx
        ).also { expandedShellCache = it }
    }

    private fun expandedShellKey(context: Context, model: TimerNotificationModel): String =
        "${model.activityName}|${model.remainingSeconds}|${model.modeLabel}|${model.sessionLabel}|${textColor(context)}"

    private fun bindCompact(
        context: Context,
        views: RemoteViews,
        model: TimerNotificationModel
    ) {
        ensureControlCache(context)
        ensureTimerSlotCache(context)
        val timerBitmap = compactTimerBitmap(
            context = context,
            model = model,
            refresh = true
        )
        views.setImageViewBitmap(R.id.notif_compact_time, timerBitmap)
        bindControlIntents(context, views, model, expanded = false)
    }

    private fun compactTimerBitmap(
        context: Context,
        model: TimerNotificationModel,
        refresh: Boolean
    ): Bitmap {
        val key = "${model.remainingSeconds}|${textColor(context)}"
        val cached = compactTimerCache
        if (!refresh && cached?.key == key) return cached.timer
        return drawTimerLabel(
            context,
            formatMmSs(model.remainingSeconds),
            textColor(context),
            expanded = false
        ).also { compactTimerCache = CompactTimerCache(key, it) }
    }

    private fun bindControlIntents(
        context: Context,
        views: RemoteViews,
        model: TimerNotificationModel,
        expanded: Boolean
    ) {
        val playPauseId = if (expanded) R.id.notif_play_pause else R.id.notif_compact_play
        val restartId = if (expanded) R.id.notif_restart else R.id.notif_compact_restart
        val skipId = if (expanded) R.id.notif_skip else R.id.notif_compact_skip
        if (expanded) {
            views.setImageViewBitmap(restartId, cachedRestart!!)
            views.setImageViewBitmap(skipId, cachedSkip!!)
            views.setImageViewBitmap(
                playPauseId,
                playPauseBitmap(
                    context,
                    model,
                    widthDp = EXPANDED_PLAY_WIDTH_DP,
                    heightDp = EXPANDED_PLAY_HEIGHT_DP
                )
            )
        } else {
            views.setImageViewBitmap(restartId, cachedCompactRestart!!)
            views.setImageViewBitmap(skipId, cachedCompactSkip!!)
            views.setImageViewBitmap(
                playPauseId,
                playPauseBitmap(
                    context,
                    model,
                    widthDp = COMPACT_PLAY_SIZE_DP,
                    heightDp = COMPACT_PLAY_SIZE_DP
                )
            )
        }
        views.setOnClickPendingIntent(
            playPauseId,
            actionPending(context, TimerNotificationReceiver.ACTION_PLAY_PAUSE, 1)
        )
        views.setOnClickPendingIntent(
            restartId,
            actionPending(context, TimerNotificationReceiver.ACTION_RESTART, 2)
        )
        views.setOnClickPendingIntent(
            skipId,
            actionPending(context, TimerNotificationReceiver.ACTION_SKIP, 3)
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

    private fun textColor(context: Context): Int {
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightMode == Configuration.UI_MODE_NIGHT_YES) TEXT_DARK else TEXT_LIGHT
    }

    private fun formatMmSs(total: Int): String {
        val safe = total.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }

    /** Fallback line for lock screens that do not render custom [RemoteViews]. */
    private fun notificationSummary(model: TimerNotificationModel): String {
        val session = model.sessionLabel?.let { " · $it" }.orEmpty()
        return "${model.activityName} · ${model.modeLabel}$session"
    }

    private fun ensureControlCache(context: Context) {
        val density = context.resources.displayMetrics.density
        if (cachedDensity == density && cachedRestart != null) return
        cachedDensity = density
        cachedRestart = drawRestart(
            context,
            widthDp = EXPANDED_RESTART_SIZE_DP,
            heightDp = EXPANDED_RESTART_SIZE_DP
        )
        cachedSkip = drawSkip(
            context,
            widthDp = skipWidthForHeight(EXPANDED_SKIP_HEIGHT_DP),
            heightDp = EXPANDED_SKIP_HEIGHT_DP
        )
        cachedPlay = drawPlayPause(
            context,
            running = false,
            widthDp = EXPANDED_PLAY_WIDTH_DP,
            heightDp = EXPANDED_PLAY_HEIGHT_DP
        )
        cachedPause = drawPlayPause(
            context,
            running = true,
            widthDp = EXPANDED_PLAY_WIDTH_DP,
            heightDp = EXPANDED_PLAY_HEIGHT_DP
        )
        cachedCompactRestart = drawRestart(
            context,
            widthDp = COMPACT_RESTART_SIZE_DP,
            heightDp = COMPACT_RESTART_SIZE_DP
        )
        cachedCompactSkip = drawSkip(
            context,
            widthDp = skipWidthForHeight(COMPACT_SKIP_HEIGHT_DP),
            heightDp = COMPACT_SKIP_HEIGHT_DP
        )
        cachedCompactPlay = drawPlayPause(
            context,
            running = false,
            widthDp = COMPACT_PLAY_SIZE_DP,
            heightDp = COMPACT_PLAY_SIZE_DP
        )
        cachedCompactPause = drawPlayPause(
            context,
            running = true,
            widthDp = COMPACT_PLAY_SIZE_DP,
            heightDp = COMPACT_PLAY_SIZE_DP
        )
        invalidateTimerSlotCache()
    }

    private fun invalidateTimerSlotCache() {
        cachedTimerSlotDensity = 0f
        cachedExpandedTimerSlot = null
        cachedCompactTimerSlot = null
    }

    private fun ensureTimerSlotCache(context: Context) {
        val density = context.resources.displayMetrics.density
        if (cachedTimerSlotDensity == density &&
            cachedExpandedTimerSlot != null &&
            cachedCompactTimerSlot != null
        ) {
            return
        }
        cachedTimerSlotDensity = density
        cachedExpandedTimerSlot = buildExpandedTimerSlot(context)
        cachedCompactTimerSlot = buildCompactTimerSlot(context)
    }

    private fun buildExpandedTimerSlot(context: Context): TimerSlotMetrics {
        val vExtraPx = ceil(dp(context, TIMER_SLOT_V_EXTRA_DP))
        val targetInnerPx = (
            px(context, EXPANDED_PLAY_HEIGHT_DP).toFloat() - vExtraPx * 2f
            ).coerceAtLeast(1f)

        var sp = 40f
        repeat(2) {
            val paint = timerPaint(context, sp, TEXT_DARK)
            val textHeight = paint.fontMetrics.descent - paint.fontMetrics.ascent
            sp *= targetInnerPx / textHeight.coerceAtLeast(1f)
        }

        return buildTimerSlot(
            context = context,
            sp = sp,
            paddingTopDp = 0f,
            paddingBottomDp = 0f
        )
    }

    private fun buildCompactTimerSlot(context: Context): TimerSlotMetrics {
        val padTopPx = ceil(dp(context, COMPACT_TIMER_PADDING_DP))
        val padBottomPx = ceil(dp(context, COMPACT_TIMER_PADDING_DP))
        val vExtraPx = ceil(dp(context, TIMER_SLOT_V_EXTRA_DP))
        val targetInnerPx = (
            px(context, COMPACT_PLAY_SIZE_DP).toFloat() -
                padTopPx -
                padBottomPx -
                vExtraPx * 2f
            ).coerceAtLeast(1f)

        var sp = 18f
        repeat(2) {
            val paint = timerPaint(context, sp, TEXT_DARK)
            val textHeight = paint.fontMetrics.descent - paint.fontMetrics.ascent
            sp *= targetInnerPx / textHeight.coerceAtLeast(1f)
        }

        return buildTimerSlot(
            context = context,
            sp = sp,
            paddingTopDp = COMPACT_TIMER_PADDING_DP,
            paddingBottomDp = COMPACT_TIMER_PADDING_DP
        )
    }

    private fun buildTimerSlot(
        context: Context,
        sp: Float,
        paddingTopDp: Float,
        paddingBottomDp: Float
    ): TimerSlotMetrics {
        val paint = timerPaint(context, sp, TEXT_DARK)
        val hPadPx = dp(context, LABEL_H_PAD_DP)
        val padTopPx = ceil(dp(context, paddingTopDp))
        val padBottomPx = ceil(dp(context, paddingBottomDp))
        val vExtraPx = ceil(dp(context, TIMER_SLOT_V_EXTRA_DP))
        val fm = paint.fontMetrics
        val minLeft = minGlyphLeft(paint)

        var maxRight = 0
        var minTop = 0
        var maxBottom = 0
        val bounds = Rect()
        for (sample in TIMER_SLOT_SAMPLES) {
            paint.getTextBounds(sample, 0, sample.length, bounds)
            maxRight = max(maxRight, bounds.right)
            minTop = min(minTop, bounds.top)
            maxBottom = max(maxBottom, bounds.bottom)
        }

        val textX = hPadPx - minLeft
        val widthPx = ceil(textX + maxRight + hPadPx).toInt().coerceAtLeast(1)
        val baselineY = padTopPx + vExtraPx - fm.ascent
        val heightPx = ceil(
            padTopPx + vExtraPx + fm.descent - fm.ascent + padBottomPx + vExtraPx
        ).toInt().coerceAtLeast(1)
        val inkTopFromTop = baselineY + minTop
        val inkBottomFromTop = baselineY + maxBottom
        val inkCenterFromTop = (inkTopFromTop + inkBottomFromTop) / 2f

        return TimerSlotMetrics(
            widthPx = widthPx,
            heightPx = heightPx,
            textX = textX,
            baselineY = baselineY,
            inkTopFromTop = inkTopFromTop,
            inkBottomFromTop = inkBottomFromTop,
            inkCenterFromTop = inkCenterFromTop,
            inkLeftFromLeft = hPadPx,
            sp = sp
        )
    }

    private fun drawTimerLabel(
        context: Context,
        text: String,
        color: Int,
        expanded: Boolean
    ): Bitmap {
        ensureTimerSlotCache(context)
        val slot = if (expanded) cachedExpandedTimerSlot!! else cachedCompactTimerSlot!!
        val paint = timerPaint(context, slot.sp, color)
        val bitmap = Bitmap.createBitmap(slot.widthPx, slot.heightPx, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, slot.textX, slot.baselineY, paint)
        return bitmap
    }

    private fun timerPaint(context: Context, sp: Float, color: Int): TextPaint {
        return labelPaint(context, sp, color)
    }

    private fun skipWidthForHeight(heightDp: Float): Float = heightDp * SKIP_ASPECT_RATIO

    private fun playPauseBitmap(
        context: Context,
        model: TimerNotificationModel,
        widthDp: Float,
        heightDp: Float
    ): Bitmap {
        val expanded = heightDp >= EXPANDED_PLAY_HEIGHT_DP - 0.5f
        return if (expanded) {
            if (model.running) cachedPause!! else cachedPlay!!
        } else {
            if (model.running) cachedCompactPause!! else cachedCompactPlay!!
        }
    }

    private fun drawPlayPause(
        context: Context,
        running: Boolean,
        widthDp: Float = 44f,
        heightDp: Float = 43f
    ): Bitmap {
        return PlayPauseMorphBitmap.draw(
            context = context,
            progress = if (running) 0f else 1f,
            widthDp = widthDp,
            heightDp = heightDp,
            bgColor = PlayPauseMorphBitmap.RED_BG,
            glyphColor = PlayPauseMorphBitmap.GLYPH_ON_RED
        )
    }

    private fun drawRestart(
        context: Context,
        widthDp: Float = 28f,
        heightDp: Float? = null
    ): Bitmap {
        val width = px(context, widthDp)
        val height = heightDp?.let { px(context, it) }
            ?: ceil(width * RESTART_BOUNDS.height() / RESTART_BOUNDS.width())
                .toInt()
                .coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val strokeWidth = RESTART_STROKE / RESTART_BOUNDS.width() * width.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = RED
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val inset = strokeWidth / 2f + dp(context, 1.5f)
        drawSvgStroke(
            canvas,
            RESTART,
            RESTART_BOUNDS,
            RectF(inset, inset, width - inset, height - inset),
            paint
        )
        return bitmap
    }

    private fun drawSkip(
        context: Context,
        widthDp: Float = 32f,
        heightDp: Float? = null
    ): Bitmap {
        val width = px(context, widthDp)
        val height = heightDp?.let { px(context, it) }
            ?: ceil(width * SKIP_BOUNDS.height() / SKIP_BOUNDS.width())
                .toInt()
                .coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED }
        val inset = dp(context, 1f)
        val dst = RectF(inset, inset, width - inset, height - inset)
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
        Matrix().apply { setRectToRect(src, dst, Matrix.ScaleToFit.CENTER) }

    private fun drawLabel(
        context: Context,
        text: String,
        sp: Float,
        color: Int,
        maxWidthPx: Float = Float.MAX_VALUE,
        verticalPaddingDp: Float = 0f,
        paddingTopDp: Float = 0f,
        paddingBottomDp: Float = 0f,
        tightBottom: Boolean = false,
        tightBounds: Boolean = false
    ): Bitmap = drawLabelBitmap(
        context,
        text,
        sp,
        color,
        maxWidthPx,
        verticalPaddingDp,
        paddingTopDp,
        paddingBottomDp,
        tightBottom,
        tightBounds
    ).bitmap

    private fun drawLabelBitmap(
        context: Context,
        text: String,
        sp: Float,
        color: Int,
        maxWidthPx: Float = Float.MAX_VALUE,
        verticalPaddingDp: Float = 0f,
        paddingTopDp: Float = 0f,
        paddingBottomDp: Float = 0f,
        tightBottom: Boolean = false,
        tightBounds: Boolean = false
    ): LabelBitmap {
        val paint = labelPaint(context, sp, color)
        val shown = if (maxWidthPx < Float.MAX_VALUE) {
            TextUtils.ellipsize(text, paint, maxWidthPx, TextUtils.TruncateAt.END).toString()
        } else {
            text
        }
        if (shown.isEmpty()) {
            return LabelBitmap(
                bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888),
                inkTop = 0f,
                inkBottom = 0f,
                inkLeft = 0f
            )
        }
        val padX = ceil(dp(context, LABEL_H_PAD_DP))
        val padTop = ceil(
            dp(
                context,
                paddingTopDp.takeIf { it > 0f } ?: verticalPaddingDp
            )
        )
        val padBottom = ceil(
            dp(
                context,
                paddingBottomDp.takeIf { it > 0f } ?: verticalPaddingDp
            )
        )
        if (tightBounds) {
            val bounds = Rect()
            paint.getTextBounds(shown, 0, shown.length, bounds)
            val width = (bounds.width() + padX * 2f).toInt().coerceAtLeast(1)
            val height = (bounds.height() + padTop + padBottom).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val drawY = padTop - bounds.top.toFloat()
            Canvas(bitmap).drawText(
                shown,
                padX - bounds.left.toFloat(),
                drawY,
                paint
            )
            return LabelBitmap(
                bitmap = bitmap,
                inkTop = padTop.toFloat(),
                inkBottom = (padTop + bounds.height()).toFloat(),
                inkLeft = (padX - bounds.left).toFloat()
            )
        }
        val fm = paint.fontMetrics
        val bounds = Rect()
        paint.getTextBounds(shown, 0, shown.length, bounds)
        val width = (ceil(paint.measureText(shown)) + padX * 2f).toInt().coerceAtLeast(1)
        val textHeight = if (tightBottom) {
            ceil(-fm.ascent + dp(context, 1f))
        } else {
            ceil(fm.descent - fm.ascent)
        }
        val height = (textHeight + padTop + padBottom).toInt().coerceAtLeast(1)
        val baselineY = padTop - fm.ascent
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(shown, padX, baselineY, paint)
        return LabelBitmap(
            bitmap = bitmap,
            inkTop = baselineY + bounds.top,
            inkBottom = baselineY + bounds.bottom,
            inkLeft = padX + bounds.left
        )
    }

    private fun minGlyphLeft(paint: TextPaint): Int {
        var minLeft = 0
        val bounds = Rect()
        for (index in TIMER_GLYPHS.indices) {
            paint.getTextBounds(TIMER_GLYPHS, index, index + 1, bounds)
            minLeft = min(minLeft, bounds.left)
        }
        return minLeft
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

    private fun px(context: Context, dpValue: Float): Int =
        ceil(dp(context, dpValue)).toInt().coerceAtLeast(1)

    private fun dp(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density
}
