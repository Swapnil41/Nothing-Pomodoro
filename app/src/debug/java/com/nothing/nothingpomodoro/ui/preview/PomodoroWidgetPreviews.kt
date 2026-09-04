package com.nothing.nothingpomodoro.ui.preview

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nothing.nothingpomodoro.widget.PomodoroWidgetLayoutConstants
import com.nothing.nothingpomodoro.widget.PomodoroWidgetModel
import com.nothing.nothingpomodoro.widget.PomodoroWidgetPreviewModel
import com.nothing.nothingpomodoro.widget.PomodoroWidgetRenderer
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme

/**
 * Renders the real widget [RemoteViews] layout with sample [model] data.
 * Tweak [PomodoroWidgetLayoutConstants] to adjust pill size, typography, and spacing.
 */
@Composable
fun PomodoroWidgetCardPreview(
    model: PomodoroWidgetModel,
    modifier: Modifier = Modifier,
    background: Color = Color.Black
) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier
            .clip(
                RoundedCornerShape(
                    PomodoroWidgetLayoutConstants.pillCornerRadiusDp(
                        PomodoroWidgetLayoutConstants.PILL_WIDTH_DP,
                        PomodoroWidgetLayoutConstants.PILL_HEIGHT_DP
                    ).dp
                )
            )
            .background(background),
        factory = { FrameLayout(it) },
        update = { host ->
            host.removeAllViews()
            PomodoroWidgetRenderer.createPreviewRemoteViews(context, model).apply(context, host)
        }
    )
}

@Preview(
    name = "Widget — idle Activity (25/00)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 80,
    heightDp = 136
)
@Composable
private fun PomodoroWidgetIdlePreview() {
    NothingPomodoroTheme {
        Surface(color = Color.Black) {
            PomodoroWidgetCardPreview(
                model = PomodoroWidgetPreviewModel.idleActivity,
                modifier = Modifier
                    .padding(16.dp)
                    .size(
                        width = PomodoroWidgetLayoutConstants.PILL_WIDTH_DP.dp,
                        height = PomodoroWidgetLayoutConstants.PILL_HEIGHT_DP.dp
                    )
            )
        }
    }
}

@Preview(
    name = "Widget — focus running + progress",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 80,
    heightDp = 136
)
@Composable
private fun PomodoroWidgetFocusRunningPreview() {
    NothingPomodoroTheme {
        Surface(color = Color.Black) {
            PomodoroWidgetCardPreview(
                model = PomodoroWidgetPreviewModel.focusRunning,
                modifier = Modifier
                    .padding(16.dp)
                    .size(
                        width = PomodoroWidgetLayoutConstants.PILL_WIDTH_DP.dp,
                        height = PomodoroWidgetLayoutConstants.PILL_HEIGHT_DP.dp
                    )
            )
        }
    }
}

@Preview(
    name = "Widget — break running",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 80,
    heightDp = 136
)
@Composable
private fun PomodoroWidgetBreakPreview() {
    NothingPomodoroTheme {
        Surface(color = Color.Black) {
            PomodoroWidgetCardPreview(
                model = PomodoroWidgetPreviewModel.breakRunning,
                modifier = Modifier
                    .padding(16.dp)
                    .size(
                        width = PomodoroWidgetLayoutConstants.PILL_WIDTH_DP.dp,
                        height = PomodoroWidgetLayoutConstants.PILL_HEIGHT_DP.dp
                    )
            )
        }
    }
}
