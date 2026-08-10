package com.nothing.nothingpomodoro

import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphEngine
import com.nothing.nothingpomodoro.data.repository.SessionRepository
import com.nothing.nothingpomodoro.ui.viewmodel.DashboardTaskSummary
import com.nothing.nothingpomodoro.ui.viewmodel.DashboardUiState
import com.nothing.nothingpomodoro.ui.viewmodel.DashboardViewModel
import androidx.activity.compose.LocalActivity
import androidx.activity.ComponentActivity
import coil.ImageLoader
import com.nothing.nothingpomodoro.ui.components.TaskSvgIcon
import com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.nothing.nothingpomodoro.ui.interaction.smoothClick
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.DarkGrey
import com.nothing.nothingpomodoro.ui.theme.DotMatrixFontFamily
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.PaperWhite

@Suppress("UnusedParameter")
@Composable
fun DashboardScreen(
    onBack: () -> Unit,
    frontPageViewModel: FrontPageViewModel,
    imageLoader: ImageLoader?,
    viewModel: DashboardViewModel = viewModel(
        viewModelStoreOwner = LocalActivity.current as ComponentActivity
    )
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val frontState by frontPageViewModel.uiState.collectAsStateWithLifecycle()

    var selectedDay by remember { mutableStateOf(LocalDate.now()) }

    val graphModel = remember(sessions, selectedDay) {
        DashboardGraphEngine.build(
            viewModel.weekDurationsForSessions(sessions, selectedDay)
        )
    }
    val uiState = viewModel.computeUiState(
        tasks = frontState.tasks,
        sessions = sessions,
        graphModel = graphModel,
        selectedDay = selectedDay
    )
    DashboardScreenContent(
        uiState = uiState,
        imageLoader = imageLoader,
        onPreviousDay = { selectedDay = selectedDay.minusDays(1) },
        onNextDay = {
            val today = LocalDate.now()
            if (selectedDay.isBefore(today)) {
                selectedDay = selectedDay.plusDays(1)
            }
        },
        onJumpToToday = { selectedDay = LocalDate.now() },
        onGraphDaySelected = { weekDayIndex ->
            val weekStart = SessionRepository.sundayStartOfWeek(selectedDay)
            val tapped = weekStart.plusDays(weekDayIndex.toLong())
            val today = LocalDate.now()
            selectedDay = if (tapped.isAfter(today)) today else tapped
        }
    )
}

@Composable
fun DashboardScreenContent(
    uiState: DashboardUiState,
    imageLoader: ImageLoader? = null,
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onJumpToToday: () -> Unit = {},
    onGraphDaySelected: (weekDayIndex: Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val graphModel = uiState.graphModel
    Scaffold(containerColor = Black, modifier = modifier) { padding ->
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
                    .padding(start = adp(35), end = adp(35))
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
                    text = uiState.selectedDayActivityLabel,
                    fontFamily = NType82FontFamily,
                    fontSize = asp(35),
                    color = PaperWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = asp(40)
                )

                Spacer(modifier = Modifier.height(adp(28)))

                Text(
                    text = uiState.selectedDayHeading,
                    fontFamily = NType82FontFamily,
                    fontSize = asp(20),
                    color = PaperWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.jumpToTodayOnDoubleTap(onJumpToToday)
                )

                Spacer(modifier = Modifier.height(adp(36)))

                DashboardGraph(
                    model = graphModel,
                    onDayColumnClick = onGraphDaySelected
                )

                Spacer(modifier = Modifier.height(adp(28)))

                DateNavigation(
                    dateLabel = uiState.dateLabel,
                    onPrevious = onPreviousDay,
                    onNext = onNextDay,
                    onJumpToToday = onJumpToToday
                )

                Spacer(modifier = Modifier.height(adp(17)))

                TaskSummaryCards(summaries = uiState.taskSummaries, imageLoader = imageLoader)
            }
        }
    }
}

@Composable
fun DateNavigation(
    dateLabel: String,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onJumpToToday: () -> Unit = {}
) {
    val chevronSlotWidth = adp(72)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(chevronSlotWidth)
                .smoothClick(onClick = onPrevious),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "<",
                color = PaperWhite,
                fontFamily = NType82FontFamily,
                fontSize = asp(28)
            )
        }

        Text(
            text = dateLabel,
            color = PaperWhite,
            fontFamily = NType82FontFamily,
            fontSize = asp(20),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .jumpToTodayOnDoubleTap(onJumpToToday)
        )

        Box(
            modifier = Modifier
                .width(chevronSlotWidth)
                .smoothClick(onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ">",
                color = PaperWhite,
                fontFamily = NType82FontFamily,
                fontSize = asp(28)
            )
        }
    }
}

@Composable
fun TaskSummaryCards(
    summaries: List<DashboardTaskSummary>,
    imageLoader: ImageLoader? = null
) {
    if (summaries.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        summaries.forEachIndexed { index, summary ->
            val isFirst = index == 0
            val isLast = index == summaries.lastIndex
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
                TaskSummaryRow(summary = summary, imageLoader = imageLoader)
            }
            if (!isLast) {
                Spacer(modifier = Modifier.height(adp(3)))
            }
        }
    }
}

@Composable
fun TaskSummaryRow(
    summary: DashboardTaskSummary,
    imageLoader: ImageLoader? = null
) {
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
            Box(
                modifier = Modifier
                    .size(adp(30))
                    .padding(start = adp(3)),
                contentAlignment = Alignment.Center
            ) {
                TaskSvgIcon(
                    svgData = summary.iconSvg,
                    size = adp(30),
                    imageLoader = imageLoader
                )
            }
            Text(
                text = summary.name,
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
                text = "Activity : ${summary.activityTime}",
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                color = PaperWhite,
                textAlign = TextAlign.End,
                maxLines = 1
            )
            Text(
                text = "Total Break : ${summary.breakTime}",
                fontFamily = NType82FontFamily,
                fontSize = asp(14),
                color = PaperWhite,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

private fun Modifier.jumpToTodayOnDoubleTap(onJumpToToday: () -> Unit): Modifier =
    pointerInput(onJumpToToday) {
        detectTapGestures(onDoubleTap = { onJumpToToday() })
    }
