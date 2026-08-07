package com.nothing.nothingpomodoro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import com.nothing.nothingpomodoro.ui.preview.PREVIEW_DEVICE_1080x2392
import com.nothing.nothingpomodoro.ui.preview.PREVIEW_WIDTH_DP
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.DarkGrey
import com.nothing.nothingpomodoro.ui.theme.DotMatrixFontFamily
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme
import com.nothing.nothingpomodoro.ui.theme.PaperWhite

@Composable
fun DashboardScreen(onBack: () -> Unit) {
    Scaffold(containerColor = Black) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Black)
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    // Matches FrontPageScreen bottom task section (~line 607)
                    .padding(start = adp(40), end = adp(40))
                    .padding(top = adp(118)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Dashboard",
                    fontFamily = DotMatrixFontFamily,
                    fontSize = asp(58),
                    color = PaperWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(adp(30)))

                Text(
                    text = "06 Hrs, 15 Mins",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(35),
                    color = PaperWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = asp(40)
                )

                Spacer(modifier = Modifier.height(adp(28)))

                Text(
                    text = "Today",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(25),
                    color = PaperWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(adp(36)))

                DashboardGraph()

                Spacer(modifier = Modifier.height(adp(28)))

                DateNavigation()

                Spacer(modifier = Modifier.height(adp(17)))

                TaskSummaryCards()
            }
        }
    }
}

@Composable
fun DateNavigation() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "<",
            color = PaperWhite,
            fontFamily = NType82FontFamily,
            fontSize = asp(28),
            modifier = Modifier.padding(horizontal = adp(20))
        )

        Text(
            text = "Sat 11 Jul",
            color = PaperWhite,
            fontFamily = NType82FontFamily,
            fontSize = asp(25),
            textAlign = TextAlign.Center
        )

        Text(
            text = ">",
            color = PaperWhite,
            fontFamily = NType82FontFamily,
            fontSize = asp(28),
            modifier = Modifier.padding(horizontal = adp(20))
        )
    }
}

@Composable
fun TaskSummaryCards() {
    val sampleTasks = listOf(
        TaskSummary(Icons.Outlined.MenuBook, "Study", "1 Hour, 15 mins", "40 mins"),
        TaskSummary(Icons.Outlined.WorkOutline, "Work", "50 mins", "25 mins"),
        TaskSummary(Icons.Outlined.Palette, "Design", "50 mins", "25 mins")
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        sampleTasks.forEachIndexed { index, task ->
            val isFirst = index == 0
            val isLast = index == sampleTasks.lastIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = if (isFirst) adp(19) else adp(4),
                            topEnd = if (isFirst) adp(19) else adp(4),
                            bottomStart = if (isLast) adp(19) else adp(4),
                            bottomEnd = if (isLast) adp(19) else adp(4)
                        )
                    )
                    .background(DarkGrey)
                    .padding(horizontal = adp(16))
            ) {
                TaskSummaryRow(task)
            }
            if (!isLast) {
                Spacer(modifier = Modifier.height(adp(3)))
            }
        }
    }
}

data class TaskSummary(
    val icon: ImageVector,
    val name: String,
    val activityTime: String,
    val breakTime: String
)

@Composable
fun TaskSummaryRow(task: TaskSummary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(adp(56)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = task.icon,
                contentDescription = task.name,
                tint = PaperWhite,
                modifier = Modifier
                    .size(adp(30))
                    .padding(start = adp(3))
            )
            Text(
                text = task.name,
                fontFamily = NType82FontFamily,
                fontSize = asp(20),
                color = PaperWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = adp(12))
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(adp(4)),
            modifier = Modifier.padding(start = adp(8))
        ) {
            Text(
                text = "Activity : ${task.activityTime}",
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                color = PaperWhite,
                textAlign = TextAlign.End,
                maxLines = 1
            )
            Text(
                text = "Total Break : ${task.breakTime}",
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                color = PaperWhite,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

@Preview(
    name = "Dashboard Screen (1080×2392)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    device = PREVIEW_DEVICE_1080x2392,
    showSystemUi = true
)
@Composable
private fun DashboardScreenPreview() {
    NothingPomodoroTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Black) {
            DashboardScreen(onBack = {})
        }
    }
}

@Preview(
    name = "Task summary list (1080×2392 width)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    device = PREVIEW_DEVICE_1080x2392
)
@Composable
private fun TaskSummaryCardsPreview() {
    NothingPomodoroTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Black)
                .padding(start = adp(40), end = adp(40)),
            color = Black
        ) {
            TaskSummaryCards()
        }
    }
}

@Preview(
    name = "Date Navigation (1080×2392 width)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun DateNavigationPreview() {
    NothingPomodoroTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Black)
                .padding(horizontal = adp(40)),
            color = Black
        ) {
            DateNavigation()
        }
    }
}
