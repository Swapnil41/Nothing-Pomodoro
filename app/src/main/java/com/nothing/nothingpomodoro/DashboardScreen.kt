package com.nothing.nothingpomodoro

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphModel
import com.nothing.nothingpomodoro.domain.dashboard.DashboardStatsMapper
import com.nothing.nothingpomodoro.data.repository.SessionRepository
import com.nothing.nothingpomodoro.ui.dashboard.DashboardDaySnapshot
import com.nothing.nothingpomodoro.ui.dashboard.dashboardDaySnapshotTransition
import com.nothing.nothingpomodoro.ui.dashboard.dashboardDayTransition
import com.nothing.nothingpomodoro.ui.dashboard.dashboardWeekTransition
import com.nothing.nothingpomodoro.ui.dashboard.nextWeekDayOrNull
import com.nothing.nothingpomodoro.ui.dashboard.previousWeekDay
import com.nothing.nothingpomodoro.ui.dashboard.selectedIndexInWeek
import com.nothing.nothingpomodoro.ui.dashboard.weekStartFor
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
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()

    val tasks = frontState.tasks
    val graphModel = remember(sessions, selectedDay, tasks) {
        val sessionsForGraph = DashboardStatsMapper.sessionsForExistingTasksOnSessionDay(
            sessions = sessions,
            tasks = tasks
        )
        DashboardGraphEngine.build(
            viewModel.weekDurationsForSessions(sessionsForGraph, selectedDay)
        )
    }
    val uiState = viewModel.computeUiState(
        tasks = frontState.tasks,
        sessions = sessions,
        graphModel = graphModel,
        selectedDay = selectedDay
    )
    val daySnapshot = DashboardDaySnapshot(
        day = selectedDay,
        totalActivityLine = uiState.selectedDayTotalActivityLine,
        breakRestLine = uiState.selectedDayBreakRestLine,
        heading = uiState.selectedDayHeading,
        dateLabel = uiState.dateLabel,
        summaries = uiState.taskSummaries
    )
    val weekStart = weekStartFor(selectedDay)
    val buildGraphModel: (LocalDate) -> DashboardGraphModel = { containingDay ->
        val sessionsForGraph = DashboardStatsMapper.sessionsForExistingTasksOnSessionDay(
            sessions = sessions,
            tasks = tasks
        )
        DashboardGraphEngine.build(
            viewModel.weekDurationsForSessions(sessionsForGraph, containingDay)
        )
    }
    DashboardScreenContent(
        daySnapshot = daySnapshot,
        weekStart = weekStart,
        selectedDay = selectedDay,
        buildGraphModel = buildGraphModel,
        imageLoader = imageLoader,
        onPreviousDay = { viewModel.updateSelectedDay(selectedDay.minusDays(1)) },
        onNextDay = {
            val today = LocalDate.now()
            if (selectedDay.isBefore(today)) {
                viewModel.updateSelectedDay(selectedDay.plusDays(1))
            }
        },
        onPreviousWeek = { viewModel.updateSelectedDay(previousWeekDay(selectedDay)) },
        onNextWeek = {
            nextWeekDayOrNull(selectedDay)?.let { viewModel.updateSelectedDay(it) }
        },
        onJumpToToday = { viewModel.updateSelectedDay(LocalDate.now()) },
        onGraphDaySelected = { weekDayIndex ->
            val weekStart = SessionRepository.sundayStartOfWeek(selectedDay)
            val tapped = weekStart.plusDays(weekDayIndex.toLong())
            val today = LocalDate.now()
            viewModel.updateSelectedDay(if (tapped.isAfter(today)) today else tapped)
        }
    )
}

@Composable
fun DashboardScreenContent(
    daySnapshot: DashboardDaySnapshot,
    weekStart: LocalDate,
    selectedDay: LocalDate,
    buildGraphModel: (LocalDate) -> DashboardGraphModel,
    imageLoader: ImageLoader? = null,
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {},
    onJumpToToday: () -> Unit = {},
    onGraphDaySelected: (weekDayIndex: Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showBreakRest by remember { mutableStateOf(false) }

    Scaffold(containerColor = Black, modifier = modifier) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Black)
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    // Matches FrontPageScreen bottom task section (~line 607)
                    .padding(start = adp(35), end = adp(35))
                    .padding(top = adp(118)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "dashboardTitle") {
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
                }

                item(key = "dashboardTitleSpacer") {
                    Spacer(modifier = Modifier.height(adp(30)))
                }

                item(key = "dashboardDayHeading") {
                    AnimatedContent(
                        targetState = daySnapshot,
                        contentKey = { it.day },
                        transitionSpec = { dashboardDaySnapshotTransition() },
                        label = "dashboardDayHeading"
                    ) { snapshot ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (showBreakRest) {
                                    snapshot.breakRestLine
                                } else {
                                    snapshot.totalActivityLine
                                },
                                fontFamily = NType82FontFamily,
                                fontSize = asp(28),
                                color = PaperWhite,
                                textAlign = TextAlign.Center,
                                lineHeight = asp(32),
                                modifier = Modifier.pointerInput(Unit) {
                                    detectTapGestures(onDoubleTap = { showBreakRest = !showBreakRest })
                                }
                            )

                            Spacer(modifier = Modifier.height(adp(28)))

                            Text(
                                text = snapshot.heading,
                                fontFamily = NType82FontFamily,
                                fontSize = asp(20),
                                color = PaperWhite,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.jumpToTodayOnDoubleTap(onJumpToToday)
                            )
                        }
                    }
                }

                item(key = "dashboardGraphSpacer") {
                    Spacer(modifier = Modifier.height(adp(36)))
                }

                item(key = "dashboardWeekGraph") {
                    AnimatedContent(
                        targetState = weekStart,
                        transitionSpec = { dashboardWeekTransition() },
                        label = "dashboardWeekGraph"
                    ) { animatedWeekStart ->
                        val highlightDay = animatedWeekStart.plusDays(
                            selectedIndexInWeek(animatedWeekStart, selectedDay).toLong()
                        )
                        val graphModel = remember(animatedWeekStart, highlightDay, buildGraphModel) {
                            buildGraphModel(highlightDay)
                        }
                        DashboardGraph(
                            model = graphModel,
                            selectedWeekDayIndex = selectedIndexInWeek(animatedWeekStart, selectedDay),
                            onDayColumnClick = onGraphDaySelected,
                            onSwipePreviousWeek = onPreviousWeek,
                            onSwipeNextWeek = onNextWeek
                        )
                    }
                }

                item(key = "dashboardDateNavSpacer") {
                    Spacer(modifier = Modifier.height(adp(28)))
                }

                item(key = "dashboardDayDateNav") {
                    DateNavigation(
                        dateLabel = daySnapshot.dateLabel,
                        selectedDay = daySnapshot.day,
                        onPrevious = onPreviousDay,
                        onNext = onNextDay,
                        onJumpToToday = onJumpToToday
                    )
                }

                item(key = "dashboardTasksSpacer") {
                    Spacer(modifier = Modifier.height(adp(17)))
                }

                itemsIndexed(
                    items = daySnapshot.summaries,
                    key = { _, summary -> summary.taskId }
                ) { index, summary ->
                    val isFirst = index == 0
                    val isLast = index == daySnapshot.summaries.lastIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        TaskSummaryCard(
                            summary = summary,
                            imageLoader = imageLoader,
                            isFirst = isFirst,
                            isLast = isLast,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!isLast) {
                            Spacer(modifier = Modifier.height(adp(3)))
                        }
                    }
                }

                item(key = "dashboardBottomSpacer") {
                    Spacer(modifier = Modifier.height(adp(32)))
                }
            }
        }
    }
}

@Composable
fun DateNavigation(
    dateLabel: String,
    selectedDay: LocalDate? = null,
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

        Box(
            modifier = Modifier
                .weight(1f)
                .jumpToTodayOnDoubleTap(onJumpToToday),
            contentAlignment = Alignment.Center
        ) {
            if (selectedDay != null) {
                AnimatedContent(
                    targetState = selectedDay,
                    transitionSpec = { dashboardDayTransition() },
                    label = "dashboardDateLabel"
                ) { day ->
                    DateLabelText(dateLabel = DashboardStatsMapper.formatDateLabel(day))
                }
            } else {
                DateLabelText(dateLabel = dateLabel)
            }
        }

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
private fun DateLabelText(dateLabel: String) {
    Text(
        text = dateLabel,
        color = PaperWhite,
        fontFamily = NType82FontFamily,
        fontSize = asp(20),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
    )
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
            TaskSummaryCard(
                summary = summary,
                imageLoader = imageLoader,
                isFirst = isFirst,
                isLast = isLast,
                modifier = Modifier.fillMaxWidth()
            )
            if (!isLast) {
                Spacer(modifier = Modifier.height(adp(3)))
            }
        }
    }
}

@Composable
fun TaskSummaryCard(
    summary: DashboardTaskSummary,
    imageLoader: ImageLoader?,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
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
                text = "Break & Rest : ${summary.breakTime}",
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
