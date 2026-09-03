package com.nothing.nothingpomodoro.ui.preview

import android.content.res.Configuration
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nothing.nothingpomodoro.notification.TimerNotificationModel
import com.nothing.nothingpomodoro.notification.TimerNotificationPreviewViewModel
import com.nothing.nothingpomodoro.notification.TimerNotificationRenderer
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme

private val NotificationCardDark = androidx.compose.ui.graphics.Color(0xFF2B2B2B)
private val NotificationCardLight = androidx.compose.ui.graphics.Color(0xFFECECEC)

/**
 * Renders the real notification [RemoteViews] layouts with sample [model] data.
 * Edit [com.nothing.nothingpomodoro.R.layout.notification_timer] and
 * [com.nothing.nothingpomodoro.R.layout.notification_timer_compact] in Layout Editor;
 * use these previews to see bound bitmap content.
 */
@Composable
fun TimerNotificationCardPreview(
    model: TimerNotificationModel,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    cardColor: androidx.compose.ui.graphics.Color = NotificationCardDark
) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(cardColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        factory = { FrameLayout(it) },
        update = { host ->
            host.setBackgroundColor(cardColor.toArgb())
            host.removeAllViews()
            TimerNotificationRenderer.createPreviewRemoteViews(
                context = context,
                model = model,
                expanded = expanded
            ).apply(context, host)
        }
    )
}

@Preview(
    name = "Timer notification — collapsed (dark)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationCollapsedDarkPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color.Black) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.activityRunningCollapsed,
                expanded = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Timer notification — collapsed paused (dark)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationCollapsedPausedPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color.Black) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.activityPaused,
                expanded = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Timer notification — expanded Activity (dark)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationExpandedActivityPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color.Black) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.activityRunningExpanded,
                expanded = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Timer notification — expanded Break (dark)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationExpandedBreakPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color.Black) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.breakRunning,
                expanded = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Timer notification — expanded Rest (dark)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationExpandedRestPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color.Black) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.restRunning,
                expanded = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Timer notification — expanded (light)",
    showBackground = true,
    backgroundColor = 0xFFF5F5F5,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationExpandedLightPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color(0xFFF5F5F5)) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.activityRunningExpanded,
                expanded = true,
                cardColor = NotificationCardLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Timer notification — collapsed (light)",
    showBackground = true,
    backgroundColor = 0xFFF5F5F5,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun TimerNotificationCollapsedLightPreview() {
    NothingPomodoroTheme {
        Surface(color = androidx.compose.ui.graphics.Color(0xFFF5F5F5)) {
            TimerNotificationCardPreview(
                model = TimerNotificationPreviewViewModel.activityRunningCollapsed,
                expanded = false,
                cardColor = NotificationCardLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}
