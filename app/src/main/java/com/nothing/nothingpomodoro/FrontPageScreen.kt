package com.nothing.nothingpomodoro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.lifecycle.DefaultLifecycleObserver
import com.nothing.nothingpomodoro.ui.interaction.smoothClick
import com.nothing.nothingpomodoro.ui.navigation.IconAnchor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import coil.compose.AsyncImage
import coil.ImageLoader
import coil.request.ImageRequest
import com.nothing.nothingpomodoro.model.Task
import com.nothing.nothingpomodoro.model.TimerMode
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.DarkGrey
import com.nothing.nothingpomodoro.ui.theme.DotMatrixFontFamily
import com.nothing.nothingpomodoro.ui.theme.NType82FontFamily
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import com.nothing.nothingpomodoro.ui.theme.QuickSilver
import com.nothing.nothingpomodoro.ui.theme.SignatureRed
import com.nothing.nothingpomodoro.viewmodel.FrontPageUiState
import com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel
import kotlinx.coroutines.delay

/**
 * Touch target for the top bar icons, matching the 48dp minimum recommended for tappable controls.
 * The icons still draw at 30dp; [TOP_ICON_TOUCH_INSET] is the resulting margin on every side and is
 * subtracted from the surrounding padding so nothing moves on screen.
 */
private const val TOP_ICON_TOUCH_SIZE = 48
private const val TOP_ICON_TOUCH_INSET = (TOP_ICON_TOUCH_SIZE - 30) / 2

/**
 * A top bar icon and its enlarged touch target. The anchor is measured from the glyph rather than
 * the touch target, so a screen revealed from this icon grows out of what the user actually sees.
 */
@Composable
private fun TopBarIcon(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onPositioned: (IconAnchor) -> Unit
) {
    Box(
        modifier = Modifier
            .size(adp(TOP_ICON_TOUCH_SIZE))
            .smoothClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = PaperWhite,
            modifier = Modifier
                .size(adp(30))
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInRoot()
                    onPositioned(
                        IconAnchor(
                            center = Offset(
                                bounds.left + bounds.width / 2f,
                                bounds.top + bounds.height / 2f
                            ),
                            size = Size(bounds.width, bounds.height)
                        )
                    )
                }
        )
    }
}

@Composable
fun FrontPageScreen(
    viewModel: FrontPageViewModel,
    onNavigateToDashboard: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDashboardIconPositioned: (IconAnchor) -> Unit = {},
    onSettingsIconPositioned: (IconAnchor) -> Unit = {},
    onPickIcon: () -> Unit = {},
    getSelectedIconUri: () -> Uri? = { null },
    clearSelectedIconUri: () -> Unit = {},
    imageLoader: ImageLoader? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val window = (view.context as? android.app.Activity)?.window
    val insetsController = window?.let { WindowInsetsControllerCompat(it, view) }

    // Hide system UI when AOD is visible
    LaunchedEffect(uiState.isAodVisible) {
        if (uiState.isAodVisible) {
            insetsController?.let {
                it.hide(WindowInsetsCompat.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            window?.let { WindowCompat.setDecorFitsSystemWindows(it, false) }
        } else {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            window?.let { WindowCompat.setDecorFitsSystemWindows(it, true) }
        }
    }

    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, insetsController, window, viewModel) {
        val observer = object : DefaultLifecycleObserver {
            override fun onPause(owner: androidx.lifecycle.LifecycleOwner) {
                insetsController?.show(WindowInsetsCompat.Type.systemBars())
                window?.let { WindowCompat.setDecorFitsSystemWindows(it, true) }
                viewModel.setAodVisible(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    FrontPageContent(
        uiState = uiState,
        modifier = modifier,
        onNavigateToDashboard = onNavigateToDashboard,
        onNavigateToSettings = onNavigateToSettings,
        onDashboardIconPositioned = onDashboardIconPositioned,
        onSettingsIconPositioned = onSettingsIconPositioned,
        onTogglePlayPause = viewModel::togglePlayPause,
        onRestart = viewModel::restart,
        onSkip = viewModel::skip,
        onSelectTask = viewModel::selectTask,
        onEditTask = viewModel::showEditTaskDialog,
        onAddTask = viewModel::showAddTaskDialog,
        onDismissTaskDialog = viewModel::dismissTaskDialog,
        onSaveTask = viewModel::saveTask,
        onPickIcon = onPickIcon,
        getSelectedIconUri = getSelectedIconUri,
        clearSelectedIconUri = clearSelectedIconUri,
        imageLoader = imageLoader,
        onDeleteTask = viewModel::deleteTask,
        onGlyphToggle = viewModel::setGlyphEnabled,
        onToggleFocusMode = viewModel::toggleFocusMode,
        onPillSwipeLeft = viewModel::onPillSwipeLeft,
        onPillSwipeRight = viewModel::onPillSwipeRight,
        onMinutesDoubleTap = viewModel::onMinutesDoubleTap,
        onRestMinutesScrollDrag = viewModel::onRestMinutesScrollDrag,
        onResetAfterCompletion = viewModel::resetAfterCompletion,
        onSetAodVisible = { viewModel.setAodVisible(it) }
    )
}

@Composable
private fun FrontPageContent(
    uiState: FrontPageUiState,
    onNavigateToDashboard: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDashboardIconPositioned: (IconAnchor) -> Unit = {},
    onSettingsIconPositioned: (IconAnchor) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
    onSkip: () -> Unit,
    onSelectTask: (String) -> Unit,
    onEditTask: (String) -> Unit,
    onAddTask: () -> Unit,
    onDismissTaskDialog: () -> Unit,
    onSaveTask: (String, String?, Int, Int, Int) -> Unit,
    onPickIcon: () -> Unit,
    getSelectedIconUri: () -> Uri?,
    clearSelectedIconUri: () -> Unit,
    imageLoader: ImageLoader?,
    onDeleteTask: (String) -> Unit,
    onGlyphToggle: (Boolean) -> Unit,
    onToggleFocusMode: () -> Unit,
    onPillSwipeLeft: () -> Unit,
    onPillSwipeRight: () -> Unit,
    onMinutesDoubleTap: () -> Unit,
    onRestMinutesScrollDrag: (Float) -> Unit,
    onResetAfterCompletion: () -> Unit,
    onSetAodVisible: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonColor = SignatureRed
    val minutesText = uiState.timerMinutes.toString().padStart(2, '0')
    val secondsText = uiState.timerSeconds.toString().padStart(2, '0')
    var pillDrag by remember { mutableFloatStateOf(0f) }
    var scrollDrag by remember { mutableFloatStateOf(0f) }

    // Inactivity detection for AOD
    var lastInteractionTime by remember { mutableStateOf(System.currentTimeMillis()) }

    // Reset inactivity timer on any interaction
    LaunchedEffect(uiState.isTimerRunning, uiState.isAodVisible) {
        if (uiState.isTimerRunning && !uiState.isAodVisible) {
            lastInteractionTime = System.currentTimeMillis()
        }
    }

    // Reset inactivity timer on user interaction
    val resetInactivity = {
        if (!uiState.isAodVisible) {
            lastInteractionTime = System.currentTimeMillis()
        }
    }

    // Check for inactivity and enter AOD mode
    LaunchedEffect(uiState.isTimerRunning, uiState.keepScreenAwake, uiState.alwaysOnDisplay, uiState.isAodVisible, lastInteractionTime) {
        if (uiState.isTimerRunning && uiState.keepScreenAwake && uiState.alwaysOnDisplay && !uiState.isAodVisible) {
            while (true) {
                delay(1000)
                val elapsed = System.currentTimeMillis() - lastInteractionTime
                if (elapsed >= 3000) { // 3 seconds of inactivity
                    onSetAodVisible(true)
                    break
                }
            }
        }
    }

    // Blinking animation for all sets complete (GPU-friendly; avoids manual state stepping)
    val infiniteTransition = rememberInfiniteTransition(label = "completeBlink")
    val animatedCompleteAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "completeBlinkAlpha"
    )
    val completeBlinkAlpha = if (uiState.allSetsComplete) animatedCompleteAlpha else 1f
    LaunchedEffect(uiState.allSetsComplete) {
        if (uiState.allSetsComplete) {
            delay(3000)
            onResetAfterCompletion()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // AOD Overlay
        if (uiState.isAodVisible) {
            AodTimerOverlay(
                minutesText = minutesText,
                secondsText = secondsText,
                onExit = { onSetAodVisible(false) }
            )
        }

        // Normal UI (hidden when AOD is visible)
        AnimatedVisibility(
            visible = !uiState.isAodVisible,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Black)
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .verticalScroll(rememberScrollState())
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { resetInactivity() }
                        )
                    }
            ) {
                // ── TOP BAR ──────────────────────────────────────────
                if (!uiState.isFocusMode) {
                    // Padding is inset by TOP_ICON_TOUCH_INSET because each icon now sits inside a
                    // larger touch target; the icons themselves stay exactly where they were.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = adp(27 - TOP_ICON_TOUCH_INSET),
                                end = adp(27 - TOP_ICON_TOUCH_INSET),
                                top = adp(16 - TOP_ICON_TOUCH_INSET),
                                bottom = adp(0)
                    ),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TopBarIcon(
                    imageVector = Icons.Filled.InsertChart,
                    contentDescription = "Dashboard",
                    onClick = onNavigateToDashboard,
                    onPositioned = onDashboardIconPositioned
                )
                TopBarIcon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    onClick = onNavigateToSettings,
                    onPositioned = onSettingsIconPositioned
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = adp(24), end = adp(24)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!uiState.isFocusMode) {

                // ── GAP FROM ICONS BOTTOM TO PILL TOP ─────────
                // Reduced by the touch inset the top bar gained below the icons.
                Spacer(modifier = Modifier.height(adp(118 - TOP_ICON_TOUCH_INSET)))

                // ── PILL WITH DOTS INSIDE ──────────────────────
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = adp(131), height = adp(57))
                        .clip(RoundedCornerShape(adp(38)))
                        .background(SignatureRed)
                        .pointerInput(uiState.canAccessRest, uiState.currentMode) {
                            detectHorizontalDragGestures(
                                onDragStart = { pillDrag = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    pillDrag += dragAmount
                                    if (pillDrag < -100f && uiState.canAccessRest) {
                                        onPillSwipeLeft()
                                        pillDrag = 0f
                                    } else if (pillDrag > 100f && uiState.canAccessRest &&
                                        uiState.currentMode == TimerMode.REST
                                    ) {
                                        onPillSwipeRight()
                                        pillDrag = 0f
                                    }
                                },
                                onDragEnd = { pillDrag = 0f }
                            )
                        }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(top = adp(15))
                    ) {
                        // ── PILL TEXT ──────────────────────────
                        Text(
                            text = uiState.pillLabel,
                            fontFamily = NType82FontFamily,
                            fontSize = asp(20),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )

                        // ── NAVIGATION DOTS INSIDE PILL ────────
                        Spacer(modifier = Modifier.height(adp(6)))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(adp(4)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val leftActive = uiState.currentMode != TimerMode.REST
                            val rightActive = uiState.currentMode == TimerMode.REST
                            Box(
                                modifier = Modifier
                                    .size(adp(8))
                                    .clip(CircleShape)
                                    .background(
                                        if (!uiState.showNavigationDots) Color.Transparent
                                        else if (leftActive) Color(0xFF1B1B1D)
                                        else Color(0xFFA7A7A7)
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(adp(8))
                                    .clip(CircleShape)
                                    .background(
                                        if (!uiState.showNavigationDots) Color.Transparent
                                        else if (rightActive) Color(0xFF1B1B1D)
                                        else Color(0xFFA7A7A7)
                                    )
                            )
                        }
                    }
                }

                // ── GAP FROM PILL TO TIMER ─────────────────────
                Spacer(modifier = Modifier.height(adp(24)))
            }

            // ── TIMER MM ──────────────────────────────────────
            val minutesModifier = Modifier
                .then(
                    if (uiState.isRestMinutesScrolling) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { scrollDrag = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    scrollDrag += dragAmount
                                    if (scrollDrag < -80f) {
                                        onRestMinutesScrollDrag(-100f)
                                        scrollDrag = 0f
                                    } else if (scrollDrag > 80f) {
                                        onRestMinutesScrollDrag(100f)
                                        scrollDrag = 0f
                                    }
                                },
                                onDragEnd = { scrollDrag = 0f }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .pointerInput(uiState.keepScreenAwake) {
                    detectTapGestures(
                        onDoubleTap = { onMinutesDoubleTap() }

                    )
                }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = minutesModifier.fillMaxWidth()
            ) {
                if (uiState.isRestMinutesScrolling && uiState.currentMode == TimerMode.REST) {
                    // Show three values: left, centre, right
                    val prevMinute = (uiState.restMinutes - 1 + 60) % 60
                    val nextMinute = (uiState.restMinutes + 1) % 60

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        // Center text (always visible, same position as normal) - display each digit separately
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            minutesText.forEach { digit ->
                                Text(
                                    text = digit.toString(),
                                    fontFamily = DotMatrixFontFamily,
                                    fontSize = asp(115),
                                    lineHeight = asp(115),
                                    color = PaperWhite,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.width(adp(70))
                                )
                            }
                        }
                        // Left number (positioned to the left) - display each digit separately
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.CenterStart)
                        ) {
                            prevMinute.toString().padStart(2, '0').forEach { digit ->
                                Text(
                                    text = digit.toString(),
                                    fontFamily = DotMatrixFontFamily,
                                    fontSize = asp(85),
                                    lineHeight = asp(85),
                                    color = Color(0xFF666666),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.width(adp(50))
                                )
                            }
                        }
                        // Right number (positioned to the right) - display each digit separately
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        ) {
                            nextMinute.toString().padStart(2, '0').forEach { digit ->
                                Text(
                                    text = digit.toString(),
                                    fontFamily = DotMatrixFontFamily,
                                    fontSize = asp(85),
                                    lineHeight = asp(85),
                                    color = Color(0xFF666666),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.width(adp(50))
                                )
                            }
                        }
                    }
                    if (uiState.currentMode == TimerMode.REST && !uiState.isTimerRunning) {
                        Text(
                            text = "Swipe to set rest minutes (${uiState.restMinutes})",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(12),
                            color = QuickSilver,
                            modifier = Modifier.padding(top = adp(4))
                        )
                    }
                } else {
                    // Display each digit separately with fixed width for consistent spacing
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        minutesText.forEach { digit ->
                            Text(
                                text = digit.toString(),
                                fontFamily = DotMatrixFontFamily,
                                fontSize = asp(115),
                                lineHeight = asp(115),
                                color = PaperWhite,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.width(adp(70))
                            )
                        }
                    }
                }
            }

            // ── GAP BETWEEN MM AND SS ──────────────────────────
            Spacer(modifier = Modifier.height(adp(0)))

            // ── TIMER SS ──────────────────────────────────────
            // Display each digit separately with fixed width for consistent spacing
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                secondsText.forEach { digit ->
                    Text(
                        text = digit.toString(),
                        fontFamily = DotMatrixFontFamily,
                        fontSize = asp(115),
                        lineHeight = asp(115),
                        color = PaperWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.width(adp(70))
                    )
                }
            }

            if (!uiState.isFocusMode) {
// ── CURRENT SET TEXT ──────────────────────────
                if (uiState.selectedTaskId != null && uiState.currentMode != TimerMode.REST) {
                    Text(
                        text = if (uiState.allSetsComplete) "All sets complete" else "${uiState.currentSet} / ${uiState.selectedTask?.totalSets ?: 1}",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(16),
                        color = if (uiState.allSetsComplete) QuickSilver else QuickSilver,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(completeBlinkAlpha)
                    )
                }

                Spacer(modifier = Modifier.height(adp(20)))

                // ── BUTTONS ROW ───────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RestartIcon(
                        size = adp(36),
                        color = buttonColor,
                        modifier = Modifier.smoothClick(onClick = onRestart)
                    )
                    Spacer(modifier = Modifier.width(adp(16))) // restart ↔ play/pause gap (unchanged)
                    Box(
                        modifier = Modifier
                            .size(adp(50))
                            .clip(RoundedCornerShape(adp(12)))
                            .background(buttonColor)
                            .smoothClick(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Crossfade(
                            targetState = uiState.isTimerRunning,
                            animationSpec = tween(160),
                            label = "playPause"
                        ) { running ->
                        if (running) {
                            RoundedPauseIcon(size = adp(36), color = PaperWhite, modifier = Modifier.padding(start = adp(9)))
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                RoundedPlayIcon(size = adp(36), modifier = Modifier.padding(start = adp(3)))
                            }
                        }
                        }
                    }
                    Spacer(modifier = Modifier.width(adp(19))) // play/pause ↔ skip gap (change this value)
                    SkipIcon(
                        size = adp(30),
                        color = buttonColor,
                        modifier = Modifier.smoothClick(onClick = onSkip)
                    )
                }
            }
        }

        // ── BOTTOM SECTION ─────────────────────────
        if (!uiState.isFocusMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = adp(40), end = adp(40), bottom = adp(16))
            ) {
                Spacer(modifier = Modifier.height(adp(17))) // ← always 53dp gap

                if (uiState.showTaskList) {
                    uiState.tasks.forEachIndexed { index, task ->
                        key(task.id) {
                        val isFirst = index == 0
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(
                                    RoundedCornerShape(
                                        topStart = if (isFirst) adp(19) else adp(4),
                                        topEnd = if (isFirst) adp(19) else adp(4),
                                        bottomStart = adp(4),
                                        bottomEnd = adp(4)
                                    )
                                )
                                .background(DarkGrey)
                                .padding(horizontal = adp(16))
                        ) {
                            TaskListRow(
                                task = task,
                                isSelected = task.id == uiState.selectedTaskId,
                                onSelect = { onSelectTask(task.id) },
                                onEdit = { onEditTask(task.id) },
                                imageLoader = imageLoader
                            )
                        }
                        Spacer(modifier = Modifier.height(adp(3)))
                        }
                    }

                    val hasTasks = uiState.tasks.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (hasTasks) adp(4) else adp(19),
                                    topEnd = if (hasTasks) adp(4) else adp(19),
                                    bottomStart = adp(19),
                                    bottomEnd = adp(19)
                                )
                            )
                            .background(DarkGrey)
                            .smoothClick(onClick = onAddTask)
                            .padding(horizontal = adp(16))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(adp(56)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add activity",
                                tint = PaperWhite,
                                modifier = Modifier
                                    .size(adp(30))
                                    .padding(start = adp(3))
                            )
                            Text(
                                text = "Add Activity",
                                fontFamily = NType82FontFamily,
                                fontSize = asp(20),
                                color = PaperWhite,
                                modifier = Modifier.padding(start = adp(12), top = adp(8), bottom = adp(5))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(adp(17)))
                }

                // ── GLYPH TOGGLE ──────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(adp(19)))
                        .background(DarkGrey)
                        .padding(horizontal = adp(16))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(adp(56)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(adp(24))
                                .offset(x = adp(9))
                        ) {
                            val w = this.size.width
                            val h = this.size.height
                            val scaleX = w / 1000f
                            val scaleY = h / 912f

                            // Draw the C shape
                            val cPath = Path()
                            cPath.moveTo(547.052f * scaleX, 288.932f * scaleY)
                            cPath.cubicTo(
                                552.536f * scaleX, 304.488f * scaleY,
                                539.87f * scaleX, 319.506f * scaleY,
                                523.376f * scaleX, 319.506f * scaleY
                            )
                            cPath.cubicTo(
                                510.789f * scaleX, 319.506f * scaleY,
                                500.286f * scaleX, 310.492f * scaleY,
                                495.619f * scaleX, 298.802f * scaleY
                            )
                            cPath.cubicTo(
                                492.797f * scaleX, 291.734f * scaleY,
                                489.331f * scaleX, 285.172f * scaleY,
                                485.223f * scaleX, 279.118f * scaleY
                            )
                            cPath.cubicTo(
                                477.494f * scaleX, 267.517f * scaleY,
                                468.047f * scaleX, 257.778f * scaleY,
                                456.883f * scaleX, 249.901f * scaleY
                            )
                            cPath.cubicTo(
                                445.861f * scaleX, 241.881f * scaleY,
                                433.623f * scaleX, 235.866f * scaleY,
                                420.169f * scaleX, 231.856f * scaleY
                            )
                            cPath.cubicTo(
                                406.715f * scaleX, 227.845f * scaleY,
                                392.688f * scaleX, 225.84f * scaleY,
                                378.088f * scaleX, 225.84f * scaleY
                            )
                            cPath.cubicTo(
                                351.465f * scaleX, 225.84f * scaleY,
                                327.347f * scaleX, 232.572f * scaleY,
                                305.734f * scaleX, 246.034f * scaleY
                            )
                            cPath.cubicTo(
                                284.264f * scaleX, 259.497f * scaleY,
                                267.16f * scaleX, 279.333f * scaleY,
                                254.421f * scaleX, 305.542f * scaleY
                            )
                            cPath.cubicTo(
                                241.826f * scaleX, 331.751f * scaleY,
                                235.528f * scaleX, 363.904f * scaleY,
                                235.528f * scaleX, 402f * scaleY
                            )
                            cPath.cubicTo(
                                235.528f * scaleX, 440.096f * scaleY,
                                241.826f * scaleX, 472.249f * scaleY,
                                254.421f * scaleX, 498.458f * scaleY
                            )
                            cPath.cubicTo(
                                267.16f * scaleX, 524.667f * scaleY,
                                284.264f * scaleX, 544.503f * scaleY,
                                305.734f * scaleX, 557.966f * scaleY
                            )
                            cPath.cubicTo(
                                327.347f * scaleX, 571.428f * scaleY,
                                351.465f * scaleX, 578.16f * scaleY,
                                378.088f * scaleX, 578.16f * scaleY
                            )
                            cPath.cubicTo(
                                392.688f * scaleX, 578.16f * scaleY,
                                406.715f * scaleX, 576.155f * scaleY,
                                420.169f * scaleX, 572.144f * scaleY
                            )
                            cPath.cubicTo(
                                433.623f * scaleX, 568.134f * scaleY,
                                445.861f * scaleX, 562.191f * scaleY,
                                456.883f * scaleX, 554.314f * scaleY
                            )
                            cPath.cubicTo(
                                468.047f * scaleX, 546.293f * scaleY,
                                477.494f * scaleX, 536.483f * scaleY,
                                485.223f * scaleX, 524.882f * scaleY
                            )
                            cPath.cubicTo(
                                489.32f * scaleX, 518.77f * scaleY,
                                492.777f * scaleX, 512.193f * scaleY,
                                495.595f * scaleX, 505.15f * scaleY
                            )
                            cPath.cubicTo(
                                500.264f * scaleX, 493.48f * scaleY,
                                510.767f * scaleX, 484.494f * scaleY,
                                523.337f * scaleX, 484.494f * scaleY
                            )
                            cPath.cubicTo(
                                539.845f * scaleX, 484.494f * scaleY,
                                552.508f * scaleX, 499.532f * scaleY,
                                547.005f * scaleX, 515.095f * scaleY
                            )
                            cPath.cubicTo(
                                543.268f * scaleX, 525.662f * scaleY,
                                538.634f * scaleX, 535.584f * scaleY,
                                533.101f * scaleX, 544.861f * scaleY
                            )
                            cPath.cubicTo(
                                522.509f * scaleX, 562.62f * scaleY,
                                509.341f * scaleX, 577.73f * scaleY,
                                493.596f * scaleX, 590.19f * scaleY
                            )
                            cPath.cubicTo(
                                477.851f * scaleX, 602.507f * scaleY,
                                460.175f * scaleX, 611.888f * scaleY,
                                440.565f * scaleX, 618.333f * scaleY
                            )
                            cPath.cubicTo(
                                421.099f * scaleX, 624.778f * scaleY,
                                400.274f * scaleX, 628f * scaleY,
                                378.088f * scaleX, 628f * scaleY
                            )
                            cPath.cubicTo(
                                340.587f * scaleX, 628f * scaleY,
                                307.237f * scaleX, 618.834f * scaleY,
                                278.038f * scaleX, 600.502f * scaleY
                            )
                            cPath.cubicTo(
                                248.839f * scaleX, 582.17f * scaleY,
                                225.866f * scaleX, 556.104f * scaleY,
                                209.12f * scaleX, 522.304f * scaleY
                            )
                            cPath.cubicTo(
                                192.373f * scaleX, 488.504f * scaleY,
                                184f * scaleX, 448.403f * scaleY,
                                184f * scaleX, 402f * scaleY
                            )
                            cPath.cubicTo(
                                184f * scaleX, 355.597f * scaleY,
                                192.373f * scaleX, 315.496f * scaleY,
                                209.12f * scaleX, 281.696f * scaleY
                            )
                            cPath.cubicTo(
                                225.866f * scaleX, 247.896f * scaleY,
                                248.839f * scaleX, 221.83f * scaleY,
                                278.038f * scaleX, 203.498f * scaleY
                            )
                            cPath.cubicTo(
                                307.237f * scaleX, 185.166f * scaleY,
                                340.587f * scaleX, 176f * scaleY,
                                378.088f * scaleX, 176f * scaleY
                            )
                            cPath.cubicTo(
                                400.274f * scaleX, 176f * scaleY,
                                421.099f * scaleX, 179.222f * scaleY,
                                440.565f * scaleX, 185.667f * scaleY
                            )
                            cPath.cubicTo(
                                460.175f * scaleX, 192.112f * scaleY,
                                477.851f * scaleX, 201.565f * scaleY,
                                493.596f * scaleX, 214.025f * scaleY
                            )
                            cPath.cubicTo(
                                509.341f * scaleX, 226.342f * scaleY,
                                522.509f * scaleX, 241.38f * scaleY,
                                533.101f * scaleX, 259.139f * scaleY
                            )
                            cPath.cubicTo(
                                538.657f * scaleX, 268.38f * scaleY,
                                543.308f * scaleX, 278.311f * scaleY,
                                547.052f * scaleX, 288.932f * scaleY
                            )
                            cPath.close()

                            drawPath(cPath, PaperWhite)

                            // Top right circle
                            drawCircle(
                                color = PaperWhite,
                                radius = 92f * scaleX,
                                center = Offset(647f * scaleX, 92f * scaleY)
                            )

                            // Bottom center circle
                            drawCircle(
                                color = PaperWhite,
                                radius = 92f * scaleX,
                                center = Offset(369f * scaleX, 820f * scaleY)
                            )

                            // Top left circle
                            drawCircle(
                                color = PaperWhite,
                                radius = 92f * scaleX,
                                center = Offset(92f * scaleX, 92f * scaleY)
                            )
                        }
                        Text(
                            text = "Glyph Interface",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(20),
                            color = PaperWhite,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = adp(18))
                        )
                        Switch(
                            checked = uiState.isGlyphEnabled,
                            onCheckedChange = onGlyphToggle,
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedTrackColor = Color.White,
                                checkedThumbColor = Color(0xFF000000)
                            )
                        )
                    }
                    if (uiState.isGlyphEnabled) {
                        Text(
                            text = "When enabled, the Glyph light syncs with the alarm. " +

                                    "It blinks 3 times as the timer ends and " +

                                    "breathes slowly when a break begins.",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(12),
                            lineHeight = asp(14),
                            color = QuickSilver,
                            modifier = Modifier.padding(top = adp(8), bottom = adp(12))
                        )
                    }
                }
            }
        }
            }
        }
    }

    // ── TASK DIALOG ───────────────────────────────────────────
    if (uiState.showTaskDialog) {
        TaskDialog(
            editingTask = uiState.tasks.find { it.id == uiState.editingTaskId },
            onDismiss = onDismissTaskDialog,
            onSave = onSaveTask,
            onPickIcon = onPickIcon,
            getSelectedIconUri = getSelectedIconUri,
            clearSelectedIconUri = clearSelectedIconUri,
            imageLoader = imageLoader,
            onDelete = if (uiState.editingTaskId != null) {
                { onDeleteTask(uiState.editingTaskId) }
            } else null
        )
    }
}

@Composable
private fun AodTimerOverlay(
    minutesText: String,
    secondsText: String,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onExit() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Display each digit separately with fixed width for consistent spacing
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                minutesText.forEach { digit ->
                    Text(
                        text = digit.toString(),
                        fontFamily = DotMatrixFontFamily,
                        fontSize = asp(200),
                        lineHeight = asp(200),
                        color = PaperWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.width(adp(130))
                    )
                }
            }
            Spacer(modifier = Modifier.height(adp(20)))
            // Display each digit separately with fixed width for consistent spacing
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                secondsText.forEach { digit ->
                    Text(
                        text = digit.toString(),
                        fontFamily = DotMatrixFontFamily,
                        fontSize = asp(200),
                        lineHeight = asp(200),
                        color = PaperWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.width(adp(130))
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskListRow(
    task: Task,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    imageLoader: ImageLoader?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(adp(56))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onSelect() },
                    onDoubleTap = { onEdit() }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(adp(30))
                .padding(start = adp(3)),
            contentAlignment = Alignment.Center
        ) {
            if (task.iconSvg != null) {
                SvgIconCoil(
                    svgData = task.iconSvg,
                    size = adp(30),
                    imageLoader = imageLoader
                )
            }
        }
        Text(
            text = task.name,
            fontFamily = NType82FontFamily,
            fontSize = asp(20),
            color = PaperWhite,
            modifier = Modifier.weight(1f)
            .padding(start = adp(12))
        )
        Switch(
            checked = isSelected,
            onCheckedChange = { if (!isSelected) onSelect() },
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = Color.White,
                checkedThumbColor = Color(0xFF000000)
            )
        )
    }
}

@Composable
private fun TaskDialog(
    editingTask: Task?,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int, Int, Int) -> Unit,
    onPickIcon: () -> Unit,
    getSelectedIconUri: () -> Uri?,
    clearSelectedIconUri: () -> Unit,
    imageLoader: ImageLoader?,
    onDelete: (() -> Unit)? = null
) {
    android.util.Log.d("TaskDialog", "editingTask: ${editingTask?.name}, id: ${editingTask?.id}")

    var name by remember(editingTask) {
        mutableStateOf(editingTask?.name ?: "")
    }
    var iconSvg by remember(editingTask) {
        mutableStateOf(editingTask?.iconSvg)
    }
    var workMinutes by remember(editingTask) {
        mutableStateOf(((editingTask?.workDuration ?: 30 * 60) / 60).toFloat())
    }
    var breakMinutes by remember(editingTask) {
        mutableStateOf(((editingTask?.breakDuration ?: 5 * 60) / 60).toFloat())
    }
    var totalSets by remember(editingTask) {
        mutableStateOf((editingTask?.totalSets ?: 4).toFloat())
    }

    // Check if a new icon was selected from the file picker
    val selectedIconFromPicker = getSelectedIconUri()
    LaunchedEffect(selectedIconFromPicker) {
        if (selectedIconFromPicker != null) {
            iconSvg = selectedIconFromPicker.toString()
            clearSelectedIconUri()
        }
    }

    var showDeleteConfirmation by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        shape = RoundedCornerShape(adp(17)),
        modifier = Modifier
            .size(width = adp(300), height = adp(500)),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = adp(0))
                    .verticalScroll(rememberScrollState())
            ) {

                Spacer(modifier = Modifier.height(adp(10)))
                Text(
                    text = "Activity Name",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(20),
                    color = PaperWhite,
                    modifier = Modifier
                        .padding(bottom = adp(8), start = adp(16), end = adp(16))
                )

                Spacer(modifier = Modifier.height(adp(5)))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(adp(47))
                        .padding(start = adp(16), end = adp(16)),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = NType82FontFamily,
                        fontSize = asp(17),
                        color = PaperWhite
                    ),
                    singleLine = true,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF666666),
                        unfocusedBorderColor = Color(0xFF666666),
                        focusedContainerColor = Color(0xFF1E1E1E),
                        unfocusedContainerColor = Color(0xFF1E1E1E)
                    ),
                    shape = RoundedCornerShape(adp(8))
                )

                Spacer(modifier = Modifier.height(adp(17)))

                Text(
                    text = "Activity Duration",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8), start = adp(16))
                )
                Spacer(modifier = Modifier.height(adp(5)))
                SliderWithIntervals(
                    value = workMinutes,
                    onValueChange = { workMinutes = it },
                    valueRange = 0f..59f,
                    steps = 13,
                    intervals = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 59),
                    modifier = Modifier.padding(start = adp(16), end = adp(16))
                )

                Spacer(modifier = Modifier.height(adp(17)))

                Text(
                    text = "Break",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8), start = adp(16))
                )

                Spacer(modifier = Modifier.height(adp(5)))
                SliderWithIntervals(
                    value = breakMinutes,
                    onValueChange = { breakMinutes = it },
                    valueRange = 0f..59f,
                    steps = 58,
                    intervals = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 59),
                    modifier = Modifier.padding(start = adp(16), end = adp(16))
                )

                Spacer(modifier = Modifier.height(adp(17)))

                Text(
                    text = "Session Repetition",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8), start = adp(16))
                )

                Spacer(modifier = Modifier.height(adp(5)))
                SliderWithIntervals(
                    value = totalSets,
                    onValueChange = { totalSets = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    intervals = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
                    modifier = Modifier.padding(start = adp(16), end = adp(16))
                )

                Spacer(modifier = Modifier.height(adp(16)))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Icon",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(17),
                        color = PaperWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(adp(25))
                            .clip(RoundedCornerShape(adp(6)))
                            .background(Color(0xFF666666))
                            .clickable { onPickIcon() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Pick icon",
                            tint = PaperWhite,
                            modifier = Modifier.size(adp(16))
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (editingTask == null) {
                // Only show Save button for new activities

                Box(
                    modifier = Modifier
                        .size(width = adp(50), height = adp(25))
                        .clip(RoundedCornerShape(adp(25)))
                        .background(Color(0xFF666666))
                        .clickable(
                            enabled = name.isNotBlank(),
                            onClick = {
                                onSave(
                                    name.trim(),
                                    iconSvg,
                                    workMinutes.toInt().coerceAtLeast(1),
                                    breakMinutes.toInt().coerceAtLeast(1),
                                    totalSets.toInt().coerceIn(1, 10)
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Save",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(13),
                        color = PaperWhite,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Show both Save and Delete buttons for existing activities
                Row(
                    horizontalArrangement = Arrangement.spacedBy(adp(8))
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = adp(50), height = adp(25))
                            .clip(RoundedCornerShape(adp(25)))
                            .background(Color(0xFF666666))
                            .clickable(
                                enabled = name.isNotBlank(),
                                onClick = {
                                    onSave(
                                        name.trim(),
                                        iconSvg,
                                        workMinutes.toInt().coerceAtLeast(1),
                                        breakMinutes.toInt().coerceAtLeast(1),
                                        totalSets.toInt().coerceIn(1, 10)
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Save",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(13),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = adp(50), height = adp(25))
                            .clip(RoundedCornerShape(adp(25)))
                            .background(Color(0xFF666666))
                            .clickable { showDeleteConfirmation = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Delete",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(13),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            containerColor = Color(0xFF1E1E1E),
            shape = RoundedCornerShape(adp(17)),
            title = {
                Text(
                    text = "Do you want to delete the activity ?",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite
                )
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .size(width = adp(50), height = adp(17))
                        .clip(RoundedCornerShape(adp(25)))
                        .background(Color(0xFF666666))
                        .clickable {
                            onDelete?.invoke()
                            showDeleteConfirmation = false
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Yes",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(9),
                        color = PaperWhite,
                        textAlign = TextAlign.Center
                    )
                }
            },
            dismissButton = {
                Box(
                    modifier = Modifier
                        .size(width = adp(50), height = adp(17))
                        .clip(RoundedCornerShape(adp(25)))
                        .background(Color(0xFF666666))
                        .clickable { showDeleteConfirmation = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(9),
                        color = PaperWhite,
                        textAlign = TextAlign.Center
                    )
                }
            }
        )
    }
}

@Composable
private fun SvgIcon(
    svgData: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.size(size)
    ) {
        val path = parseSvgPath(svgData)
        val bounds = path.getBounds()
        
        if (bounds.width > 0 && bounds.height > 0) {
            val scaleX = size.toPx() / bounds.width
            val scaleY = size.toPx() / bounds.height
            val scale = minOf(scaleX, scaleY)
            
            val offsetX = (size.toPx() - bounds.width * scale) / 2f
            val offsetY = (size.toPx() - bounds.height * scale) / 2f
            
            withTransform({
                translate(offsetX, offsetY)
                scale(scale, scale)
                translate(-bounds.left, -bounds.top)
            }) {
                drawPath(path, Color.White)
            }
        } else {
            // Draw a simple circle as fallback to show the icon area
            drawCircle(
                color = Color.White,
                radius = size.toPx() / 4,
                center = androidx.compose.ui.geometry.Offset(size.toPx() / 2, size.toPx() / 2)
            )
        }
    }
}

@Composable
private fun SvgIconCoil(
    svgData: String,
    size: Dp,
    modifier: Modifier = Modifier,
    imageLoader: ImageLoader?
) {
    if (imageLoader == null) return
    val uri = Uri.parse(svgData)
    AsyncImage(
        model = ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
            .data(uri)
            .crossfade(true)
            .build(),
        contentDescription = null,
        imageLoader = imageLoader,
        modifier = modifier.size(size),
        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
    )
}

private fun parseViewBox(svgData: String): FloatArray? {
    val viewBoxRegex = Regex("""viewBox="([^"]*)"""")
    val match = viewBoxRegex.find(svgData) ?: return null
    val values = match.groupValues[1].split(Regex("[,\\s]+")).map { it.toFloat() }
    return if (values.size == 4) floatArrayOf(values[0], values[1], values[2], values[3]) else null
}

private fun parseSvgPath(svgData: String): Path {
    val path = Path()
    try {
        val pathDataRegex = Regex("""d="([^"]*)"""")
        val match = pathDataRegex.find(svgData)
        val pathData = match?.groupValues?.get(1) ?: return path

        val commands = parsePathCommands(pathData)
        var currentX = 0f
        var currentY = 0f
        var startX = 0f
        var startY = 0f

        for (command in commands) {
            when (command.type) {
                'M', 'm' -> {
                    val isRelative = command.type == 'm'
                    val x = if (isRelative) currentX + command.values[0] else command.values[0]
                    val y = if (isRelative) currentY + command.values[1] else command.values[1]
                    if (command.isFirst) {
                        path.moveTo(x, y)
                        startX = x
                        startY = y
                    } else {
                        path.lineTo(x, y)
                    }
                    currentX = x
                    currentY = y
                }
                'L', 'l' -> {
                    val isRelative = command.type == 'l'
                    val x = if (isRelative) currentX + command.values[0] else command.values[0]
                    val y = if (isRelative) currentY + command.values[1] else command.values[1]
                    path.lineTo(x, y)
                    currentX = x
                    currentY = y
                }
                'H', 'h' -> {
                    val isRelative = command.type == 'h'
                    val x = if (isRelative) currentX + command.values[0] else command.values[0]
                    path.lineTo(x, currentY)
                    currentX = x
                }
                'V', 'v' -> {
                    val isRelative = command.type == 'v'
                    val y = if (isRelative) currentY + command.values[0] else command.values[0]
                    path.lineTo(currentX, y)
                    currentY = y
                }
                'C', 'c' -> {
                    val isRelative = command.type == 'c'
                    val cp1x = if (isRelative) currentX + command.values[0] else command.values[0]
                    val cp1y = if (isRelative) currentY + command.values[1] else command.values[1]
                    val cp2x = if (isRelative) currentX + command.values[2] else command.values[2]
                    val cp2y = if (isRelative) currentY + command.values[3] else command.values[3]
                    val x = if (isRelative) currentX + command.values[4] else command.values[4]
                    val y = if (isRelative) currentY + command.values[5] else command.values[5]
                    path.cubicTo(cp1x, cp1y, cp2x, cp2y, x, y)
                    currentX = x
                    currentY = y
                }
                'S', 's' -> {
                    val isRelative = command.type == 's'
                    val cp2x = if (isRelative) currentX + command.values[0] else command.values[0]
                    val cp2y = if (isRelative) currentY + command.values[1] else command.values[1]
                    val x = if (isRelative) currentX + command.values[2] else command.values[2]
                    val y = if (isRelative) currentY + command.values[3] else command.values[3]
                    path.cubicTo(currentX, currentY, cp2x, cp2y, x, y)
                    currentX = x
                    currentY = y
                }
                'Z', 'z' -> {
                    path.close()
                    currentX = startX
                    currentY = startY
                }
            }
        }
    } catch (e: Exception) {
    }
    return path
}

private data class PathCommand(
    val type: Char,
    val values: List<Float>,
    val isFirst: Boolean = false
)

private fun parsePathCommands(pathData: String): List<PathCommand> {
    val commands = mutableListOf<PathCommand>()
    val regex = Regex("""([MmLlHhVvCcSsZz])([^MmLlHhVvCcSsZz]*)""")
    val matches = regex.findAll(pathData)

    for ((index, match) in matches.withIndex()) {
        val type = match.groupValues[1][0]
        val valuesStr = match.groupValues[2]
        val values = parseNumbers(valuesStr)
        commands.add(PathCommand(type, values, isFirst = index == 0))
    }

    return commands
}

private fun parseNumbers(str: String): List<Float> {
    val numbers = mutableListOf<Float>()
    val regex = Regex("""-?\d+\.?\d*""")
    for (match in regex.findAll(str)) {
        numbers.add(match.value.toFloat())
    }
    return numbers
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SliderWithIntervals(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    intervals: List<Int>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = adp(-8))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(adp(30))
        ) {
            // Invisible slider for gesture handling (on top)
            Slider(
                value = value,
                onValueChange = { newValue ->
                    // Snap to nearest interval
                    val nearestInterval = intervals.minByOrNull { kotlin.math.abs(it.toFloat() - newValue) } ?: newValue
                    onValueChange(nearestInterval.toFloat())
                },
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(adp(30))
                    .alpha(0.01f), // Nearly invisible but still receives touch events
                colors = androidx.compose.material3.SliderDefaults.colors(
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    thumbColor = Color.Transparent
                )
            )

            val sliderBarHeight = adp(10)
            val sliderBarCorner = adp(100)
            val sliderDotRadius = adp(2)
            val sliderThumbRadius = adp(12)
            val sliderInnerRadius = adp(8)

            // Custom slider with SVG design (behind)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barHeight = sliderBarHeight.toPx()
                val barY = size.height / 2 - barHeight / 2

                // Horizontal bar
                drawRoundRect(
                    color = Color(0xFF666666),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(sliderBarCorner.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width, barHeight),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, barY)
                )

                // Interval dots on the bar
                val dotRadius = sliderDotRadius.toPx()
                val segmentWidth = size.width / intervals.size

                intervals.forEachIndexed { index, _ ->
                    val x = segmentWidth * index + segmentWidth / 2
                    val y = size.height / 2
                    drawCircle(
                        color = Color.White,
                        radius = dotRadius,
                        center = androidx.compose.ui.geometry.Offset(x, y)
                    )
                }

                // Thumb
                val valueIndex = intervals.indexOf(value.toInt())
                val thumbPosition = if (valueIndex >= 0) {
                    segmentWidth * valueIndex + segmentWidth / 2
                } else {
                    // Find nearest interval if exact match not found
                    val nearestIndex = intervals.indexOfFirst { it == value.toInt() }
                    if (nearestIndex >= 0) {
                        segmentWidth * nearestIndex + segmentWidth / 2
                    } else {
                        // Fallback to proportional positioning
                        ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)) * size.width
                    }
                }
                val thumbRadius = sliderThumbRadius.toPx()
                val innerRadius = sliderInnerRadius.toPx()
                val y = size.height / 2

                // Outer thumb circle (white)
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius,
                    center = androidx.compose.ui.geometry.Offset(thumbPosition, y)
                )

                // Inner thumb circle (#666666)
                drawCircle(
                    color = Color(0xFF666666),
                    radius = innerRadius,
                    center = androidx.compose.ui.geometry.Offset(thumbPosition, y)
                )
            }
        }

        Spacer(modifier = Modifier.height(adp(7)))

        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            intervals.forEachIndexed { index, interval ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = interval.toString().padStart(2, '0'),
                        fontFamily = NType82FontFamily,
                        fontSize = asp(12),
                        color = PaperWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundedPlayIcon(
    size: Dp? = null,
    color: Color = PaperWhite,
    modifier: Modifier = Modifier
) {
    val iconSize = size ?: adp(36)
    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = iconSize * 0.8f, height = iconSize)
    ) {
        val path = androidx.compose.ui.graphics.Path()
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.1f

        val tipRadius = w * 0.1f // controls right tip roundness
        val leftRadius = w * 0.25f // controls left corners roundness

        path.moveTo(leftRadius, leftRadius * 0.5f)

// Line to right tip-top
        path.lineTo(w - tipRadius, h / 2f - tipRadius)
// Round the right tip
        path.quadraticBezierTo(
            w, h / 2f,
            w - tipRadius, h / 2f + tipRadius
        )

// Line to bottom left
        path.lineTo(leftRadius, h - leftRadius * 0.5f)
// Round bottom left corner
        path.quadraticBezierTo(
            0f, h,
            0f, h - leftRadius
        )

// Line to top left
        path.lineTo(0f, leftRadius)
// Round top left corner
        path.quadraticBezierTo(
            0f, 0f,
            leftRadius, leftRadius * 0.5f
        )

        path.close()

        drawPath(path = path, color = color)
    }
}

@Composable
private fun RoundedPauseIcon(
    size: Dp? = null,
    color: Color = PaperWhite,
    modifier: Modifier = Modifier
) {
    val iconSize = size ?: adp(36)
    androidx.compose.foundation.Canvas(
        modifier = modifier.size(iconSize)
    ) {
        val w = this.size.width
        val h = this.size.height
        val barWidth = w * 0.28f
        val cornerRadius = w * 0.15f
        val gap = w * 0.18f

        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
            size = androidx.compose.ui.geometry.Size(barWidth, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                cornerRadius, cornerRadius
            )
        )

        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(barWidth + gap, 0f),
            size = androidx.compose.ui.geometry.Size(barWidth, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                cornerRadius, cornerRadius
            )
        )
    }
}

@Composable
private fun RestartIcon(
    size: Dp? = null,
    color: Color,
    modifier: Modifier = Modifier
) {
    val iconSize = size ?: adp(32)
    Canvas(
        modifier = modifier.size(iconSize)
    ) {
        val w = this.size.width
        val h = this.size.height

        // Scale SVG coordinates (167x167) to canvas size
        val scale = w / 167f

        // Draw the main arc path
        val arcPath = Path()
        // SVG path data scaled to canvas
        arcPath.moveTo(62.625f * scale, 135.34f * scale)
        arcPath.cubicTo(
            69.4327f * scale, 138.081f * scale,
            76.7136f * scale, 139.455f * scale,
            84.0522f * scale, 139.382f * scale
        )
        arcPath.cubicTo(
            91.3907f * scale, 139.31f * scale,
            98.6431f * scale, 137.792f * scale,
            105.395f * scale, 134.917f * scale
        )
        arcPath.cubicTo(
            112.147f * scale, 132.042f * scale,
            118.267f * scale, 127.865f * scale,
            123.405f * scale, 122.624f * scale
        )
        arcPath.cubicTo(
            128.543f * scale, 117.384f * scale,
            132.598f * scale, 111.183f * scale,
            135.34f * scale, 104.375f * scale
        )
        arcPath.cubicTo(
            140.876f * scale, 90.6263f * scale,
            140.724f * scale, 75.2413f * scale,
            134.917f * scale, 61.6047f * scale
        )
        arcPath.cubicTo(
            129.11f * scale, 47.9681f * scale,
            118.124f * scale, 37.1968f * scale,
            104.375f * scale, 31.6604f * scale
        )

        drawPath(
            path = arcPath,
            color = color,
            style = Stroke(
                width = 16f * scale,
                cap = StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )

        // Draw arrowhead
        val arrowPath = Path()
        arrowPath.moveTo(104.375f * scale, 62.625f * scale)
        arrowPath.lineTo(104.375f * scale, 27.8333f * scale)
        arrowPath.lineTo(139.167f * scale, 27.8333f * scale)

        drawPath(
            path = arrowPath,
            color = color,
            style = Stroke(
                width = 16f * scale,
                cap = StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )

        // Draw 5 dots on the left side (diagonal arrangement)
        val dotRadius = 8f * scale
        val dots = listOf(
            Pair(39.1754f, 117.178f),
            Pair(76.5417f, 28.2508f),
            Pair(49.8217f, 39.1754f),
            Pair(32.2171f, 61.9291f),
            Pair(28.2508f, 90.4583f)
        )

        dots.forEach { (x, y) ->
            drawCircle(
                color = color,
                radius = dotRadius,
                center = Offset(x * scale, y * scale)
            )
        }
    }
}

@Composable
private fun SkipIcon(
    size: Dp? = null,
    color: Color,
    modifier: Modifier = Modifier
) {
    val iconSize = size ?: adp(32)
    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = iconSize * 1.1f, height = iconSize)
    ) {
        val w = this.size.width
        val h = this.size.height

        // Triangle dimensions
        val triWidth = w * 0.55f
        val triHeight = h * 0.95f
        val topY = (h - triHeight) / 2f
        val bottomY = topY + triHeight

        val tipRadius = triWidth * 0.1f
        val leftRadius = triWidth * 0.25f

        // Overlap amount — second triangle starts 30% into first
        val overlap = triWidth * 0.30f

        // ── FIRST TRIANGLE (left) ─────────────────────────
        val firstLeftX = 0f
        val firstTipX = firstLeftX + triWidth

        val firstTriangle = Path()
        firstTriangle.moveTo(firstLeftX, topY + leftRadius)
        firstTriangle.quadraticBezierTo(
            firstLeftX, topY,
            firstLeftX + leftRadius, topY + leftRadius * 0.5f
        )
        firstTriangle.lineTo(firstTipX - tipRadius, h / 2f - tipRadius)
        firstTriangle.quadraticBezierTo(
            firstTipX, h / 2f,
            firstTipX - tipRadius, h / 2f + tipRadius
        )
        firstTriangle.lineTo(firstLeftX + leftRadius, bottomY - leftRadius * 0.5f)
        firstTriangle.quadraticBezierTo(
            firstLeftX, bottomY,
            firstLeftX, bottomY - leftRadius
        )
        firstTriangle.close()

        // ── SECOND TRIANGLE (right, overlapping first) ────
        val secondLeftX = firstTipX - overlap
        val secondTipX = secondLeftX + triWidth

        val secondTriangle = Path()
        secondTriangle.moveTo(secondLeftX, topY + leftRadius)
        secondTriangle.quadraticBezierTo(
            secondLeftX, topY,
            secondLeftX + leftRadius, topY + leftRadius * 0.5f
        )
        secondTriangle.lineTo(secondTipX - tipRadius, h / 2f - tipRadius)
        secondTriangle.quadraticBezierTo(
            secondTipX, h / 2f,
            secondTipX - tipRadius, h / 2f + tipRadius
        )
        secondTriangle.lineTo(secondLeftX + leftRadius, bottomY - leftRadius * 0.5f)
        secondTriangle.quadraticBezierTo(
            secondLeftX, bottomY,
            secondLeftX, bottomY - leftRadius
        )
        secondTriangle.close()

        // Draw both triangles
        drawPath(firstTriangle, color)
        drawPath(secondTriangle, color)
    }
}

@Preview(
    name = "Task Dialog",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 300,
    heightDp = 500
)
@Composable
private fun TaskDialogPreview() {
    var name by remember { mutableStateOf("") }
    var iconSvg by remember { mutableStateOf<String?>(null) }
    var workMinutes by remember { mutableStateOf(30f) }
    var breakMinutes by remember { mutableStateOf(5f) }
    var totalSets by remember { mutableStateOf(4f) }

    NothingPomodoroTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1E1E1E))
                .padding(adp(0)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Activity Name",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8))
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(adp(33)),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = NType82FontFamily,
                        color = PaperWhite
                    ),
                    singleLine = true,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF666666),
                        unfocusedBorderColor = Color(0xFF666666),
                        focusedContainerColor = Color(0xFF1E1E1E),
                        unfocusedContainerColor = Color(0xFF1E1E1E)
                    ),
                    shape = RoundedCornerShape(adp(8))
                )

                Spacer(modifier = Modifier.height(adp(16)))

                Text(
                    text = "Activity Duration",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8))
                )
                SliderWithIntervals(
                    value = workMinutes,
                    onValueChange = { workMinutes = it },
                    valueRange = 0f..59f,
                    steps = 58,
                    intervals = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 59)
                )

                Spacer(modifier = Modifier.height(adp(16)))

                Text(
                    text = "Break",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8))
                )
                SliderWithIntervals(
                    value = breakMinutes,
                    onValueChange = { breakMinutes = it },
                    valueRange = 0f..59f,
                    steps = 58,
                    intervals = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 59)
                )

                Spacer(modifier = Modifier.height(adp(16)))

                Text(
                    text = "Session Repetition",
                    fontFamily = NType82FontFamily,
                    fontSize = asp(17),
                    color = PaperWhite,
                    modifier = Modifier.padding(bottom = adp(8))
                )
                SliderWithIntervals(
                    value = totalSets,
                    onValueChange = { totalSets = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    intervals = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
                )

                Spacer(modifier = Modifier.height(adp(16)))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Icon",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(17),
                        color = PaperWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(adp(25))
                            .clip(RoundedCornerShape(adp(6)))
                            .background(Color(0xFF666666)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Pick icon",
                            tint = PaperWhite,
                            modifier = Modifier.size(adp(16))
                        )
                    }
                }
            }
        }
    }
}
@Preview(
    name = "Front Page",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 411,
    heightDp = 891,
    showSystemUi = true
)
@Composable
private fun FrontPageScreenPreview() {
    val study = Task(
        id = "1",
        name = "Study",
        iconSvg = null,
        workDuration = 30 * 60,
        breakDuration = 5 * 60,
        totalSets = 4
    )
    NothingPomodoroTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Black) {
            FrontPageContent(
                uiState = FrontPageUiState(
                    tasks = listOf(study),
                    selectedTaskId = study.id,
                    timerMinutes = 30,
                    timerSeconds = 0
                ),
                onNavigateToDashboard = {},
                onNavigateToSettings = {},
                onTogglePlayPause = {},
                onRestart = {},
                onSkip = {},
                onSelectTask = {},
                onEditTask = {},
                onAddTask = {},
                onDismissTaskDialog = {},
                onSaveTask = { _, _, _, _, _ -> },
                onPickIcon = {},
                getSelectedIconUri = { null },
                clearSelectedIconUri = {},
                imageLoader = null,
                onDeleteTask = {},
                onGlyphToggle = {},
                onToggleFocusMode = {},
                onPillSwipeLeft = {},
                onPillSwipeRight = {},
                onMinutesDoubleTap = {},
                onRestMinutesScrollDrag = {},
                onResetAfterCompletion = {},
                onSetAodVisible = {}
            )
        }
    }
}