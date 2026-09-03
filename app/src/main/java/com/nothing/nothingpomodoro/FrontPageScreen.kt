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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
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
import com.nothing.nothingpomodoro.ui.components.PillNavigationIndicator
import com.nothing.nothingpomodoro.ui.components.PlayPauseMorphButton
import com.nothing.nothingpomodoro.ui.interaction.smoothClick
import com.nothing.nothingpomodoro.ui.aod.AodTransitionHost
import com.nothing.nothingpomodoro.ui.aod.rememberAodTransitionState
import com.nothing.nothingpomodoro.ui.navigation.IconAnchor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalDensity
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
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Touch target for the top bar icons, matching the 48dp minimum recommended for tappable controls.
 * The icons still draw at 30dp; [TOP_ICON_TOUCH_INSET] is the resulting margin on every side and is
 * subtracted from the surrounding padding so nothing moves on screen.
 */
private const val TOP_ICON_TOUCH_SIZE = 48
private const val TOP_ICON_TOUCH_INSET = (TOP_ICON_TOUCH_SIZE - 30) / 2

private const val ACTIVITY_PILL_WIDTH_DP = 131
private const val ACTIVITY_PILL_HEIGHT_DP = 57
private const val PLAY_PAUSE_BUTTON_SIZE_DP = ACTIVITY_PILL_HEIGHT_DP
private const val PLAY_PAUSE_ICON_SIZE_DP = (30 * ACTIVITY_PILL_HEIGHT_DP) / 50
private const val PLAY_PAUSE_CORNER_RADIUS_DP = 12f * ACTIVITY_PILL_HEIGHT_DP / 50f
private const val PLAY_PAUSE_RING_STROKE_DP = 1.5f * ACTIVITY_PILL_HEIGHT_DP / 50f
private const val PLAY_PAUSE_GLYPH_OFFSET_X_DP = 1.5f * ACTIVITY_PILL_HEIGHT_DP / 50f

private const val TASK_DIALOG_WIDTH_DP = 300
private const val TASK_DIALOG_HEIGHT_DP = 332
private const val DELETE_CONFIRM_DIALOG_WIDTH_DP = 368
private const val DELETE_CONFIRM_DIALOG_HEIGHT_DP = 134
private const val TASK_DIALOG_CORNER_DP = 17
private const val TASK_DIALOG_ACTION_BUTTON_WIDTH_DP = 50
private const val TASK_DIALOG_ACTION_BUTTON_HEIGHT_DP = 25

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
    onEnsureNotificationPermission: (onGrantedOrSkipped: () -> Unit) -> Unit = { it() },
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val window = (view.context as? android.app.Activity)?.window
    val insetsController = window?.let { WindowInsetsControllerCompat(it, view) }

    // Hiding the bars for AOD is sequenced to the transition, not the flag. See AodTransitionHost.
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
        onTogglePlayPause = {
            if (uiState.isTimerRunning) {
                viewModel.togglePlayPause()
            } else {
                onEnsureNotificationPermission { viewModel.togglePlayPause() }
            }
        },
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
        onToggleFocusMode = viewModel::toggleFocusMode,
        onPillSwipeLeft = viewModel::onPillSwipeLeft,
        onPillSwipeRight = viewModel::onPillSwipeRight,
        onMinutesDoubleTap = viewModel::onMinutesDoubleTap,
        onMinutesScrollDrag = viewModel::onMinutesScrollDrag,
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
    onToggleFocusMode: () -> Unit,
    onPillSwipeLeft: () -> Unit,
    onPillSwipeRight: () -> Unit,
    onMinutesDoubleTap: () -> Unit,
    onMinutesScrollDrag: (Float) -> Unit,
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

    // The timer's own final seconds already pull the app out of AOD. Blocking re-entry over the
    // same window stops the inactivity rule from starting a transition that 00:00 would cut short.
    val isFinalSeconds = (uiState.timerMinutes * 60 + uiState.timerSeconds) <= 3

    // Check for inactivity and enter AOD mode
    LaunchedEffect(uiState.isTimerRunning, uiState.keepScreenAwake, uiState.alwaysOnDisplay, uiState.isAodVisible, isFinalSeconds, lastInteractionTime) {
        if (uiState.isTimerRunning && uiState.keepScreenAwake && uiState.alwaysOnDisplay && !uiState.isAodVisible && !isFinalSeconds) {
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

    val aodTransition = rememberAodTransitionState(uiState.isAodVisible)

    AodTransitionHost(
        state = aodTransition,
        aodVisible = uiState.isAodVisible,
        minutesText = minutesText,
        secondsText = secondsText,
        onExit = { onSetAodVisible(false) },
        modifier = modifier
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
                        .size(width = adp(ACTIVITY_PILL_WIDTH_DP), height = adp(ACTIVITY_PILL_HEIGHT_DP))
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
                        PillNavigationIndicator(
                            secondSlotActive = uiState.currentMode == TimerMode.REST,
                            visible = uiState.showNavigationDots
                        )
                    }
                }

                // ── GAP FROM PILL TO TIMER ─────────────────────
                Spacer(modifier = Modifier.height(adp(24)))
            }

            // ── TIMER MM + SS (shared double-tap / swipe area) ─
            val timerEditModifier = Modifier
                .then(
                    if (uiState.isMinutesScrolling) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { scrollDrag = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    scrollDrag += dragAmount
                                    if (scrollDrag < -80f) {
                                        onMinutesScrollDrag(-100f)
                                        scrollDrag = 0f
                                    } else if (scrollDrag > 80f) {
                                        onMinutesScrollDrag(100f)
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
                modifier = timerEditModifier.fillMaxWidth()
            ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (uiState.isMinutesScrolling) {
                    // Show three values: left, centre, right
                    val prevMinute = uiState.scrollMinutesPrev
                    val nextMinute = uiState.scrollMinutesNext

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
                    if (!uiState.isTimerRunning) {
                        Text(
                            text = "Swipe to set ${uiState.scrollHintLabel} minutes (${uiState.scrollMinutes})",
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
                        verticalAlignment = Alignment.CenterVertically,
                        // Origin the AOD timer grows out of. Measured rather than assumed so it
                        // keeps up with the adaptive scaling.
                        modifier = Modifier.onGloballyPositioned {
                            aodTransition.reportMinutesBounds(it.boundsInRoot())
                        }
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

            // ── TIMER SS ──────────────────────────────────────
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        aodTransition.reportSecondsBounds(it.boundsInRoot())
                    }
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
                    // Every target is a whole number of turns, so the spin can only ever settle on
                    // the icon's original orientation, and a tap mid-spin extends it counter-
                    // clockwise instead of jumping.
                    var restartSpins by remember { mutableIntStateOf(0) }
                    val restartRotation by animateFloatAsState(
                        targetValue = restartSpins * -360f,
                        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
                        label = "restartSpin"
                    )
                    RestartIcon(
                        size = adp(36),
                        color = buttonColor,
                        rotation = restartRotation,
                        modifier = Modifier.smoothClick(
                            onClick = {
                                restartSpins++
                                onRestart()
                            }
                        )
                    )
                    Spacer(modifier = Modifier.width(adp(16))) // restart ↔ play/pause gap (unchanged)
                    PlayPauseMorphButton(
                        isRunning = uiState.isTimerRunning,
                        onClick = onTogglePlayPause,
                        containerColor = buttonColor,
                        buttonSize = adp(PLAY_PAUSE_BUTTON_SIZE_DP),
                        iconSize = adp(PLAY_PAUSE_ICON_SIZE_DP),
                        iconColor = PaperWhite,
                        playCornerRadius = adp(PLAY_PAUSE_CORNER_RADIUS_DP),
                        ringStrokeWidth = adp(PLAY_PAUSE_RING_STROKE_DP),
                        playGlyphOffsetX = adp(PLAY_PAUSE_GLYPH_OFFSET_X_DP)
                    )
                    Spacer(modifier = Modifier.width(adp(19))) // play/pause ↔ skip gap (change this value)
                    // One linear sweep per tap; the two triangles read it at different phases so the
                    // highlight crosses the icon left to right and settles unhighlighted at both ends.
                    var skipTaps by remember { mutableIntStateOf(0) }
                    val skipPulse = remember { Animatable(0f) }
                    LaunchedEffect(skipTaps) {
                        if (skipTaps > 0) {
                            skipPulse.snapTo(0f)
                            skipPulse.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 620, easing = LinearEasing)
                            )
                        }
                    }
                    SkipIcon(
                        size = adp(30),
                        color = buttonColor,
                        firstHighlight = { highlightBump(skipPulse.value, 0.34f, 0.55f) },
                        secondHighlight = { highlightBump(skipPulse.value, 0.67f, 0.55f) },
                        modifier = Modifier.smoothClick(
                            onClick = {
                                skipTaps++
                                onSkip()
                            }
                        )
                    )
                }
            }
        }

        // Most-recently-selected first, so switching an activity on lifts it to the top slot and the
        // one it replaced settles directly beneath it. Held at screen level so that hiding the list
        // — focus mode, a dialog — doesn't discard the order.
        var recentTaskOrder by remember { mutableStateOf(emptyList<String>()) }
        LaunchedEffect(uiState.selectedTaskId) {
            val selected = uiState.selectedTaskId
            if (selected != null) {
                recentTaskOrder = listOf(selected) + recentTaskOrder.filter { it != selected }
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
                    val selectedId = uiState.selectedTaskId
                    // Leading with the selected id keeps the top slot correct even when the
                    // selection changes by some path other than a tap on this list.
                    val displayOrder = remember(uiState.tasks, selectedId, recentTaskOrder) {
                        (listOfNotNull(selectedId) + recentTaskOrder + uiState.tasks.map { it.id })
                            .distinct()
                            .filter { id -> uiState.tasks.any { it.id == id } }
                    }
                    // Rows are a fixed height with a fixed spacer, so a slot change is an exact
                    // multiple of this pitch.
                    val rowPitchPx = with(LocalDensity.current) { (adp(56) + adp(3)).toPx() }

                    uiState.tasks.forEachIndexed { index, task ->
                        key(task.id) {
                        val targetIndex = displayOrder.indexOf(task.id).takeIf { it >= 0 } ?: index
                        val isFirst = targetIndex == 0
                        // Rows stay in their natural composition order and slide to their assigned
                        // slot. offset is a layout modifier, so taps follow the card as it moves.
                        val slideY by animateFloatAsState(
                            targetValue = rowPitchPx * (targetIndex - index),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "taskSlide"
                        )
                        val topCorner by animateDpAsState(
                            targetValue = if (isFirst) adp(19) else adp(4),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "taskTopCorner"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(0, slideY.roundToInt()) }
                                .clip(
                                    RoundedCornerShape(
                                        topStart = topCorner,
                                        topEnd = topCorner,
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
    // Durations are set by double-tapping the timer on the front page, so they are only carried
    // through this dialog unchanged.
    val workMinutes = (editingTask?.workDuration ?: 30 * 60) / 60
    val breakMinutes = (editingTask?.breakDuration ?: 5 * 60) / 60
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
        shape = RoundedCornerShape(adp(TASK_DIALOG_CORNER_DP)),
        modifier = Modifier
            .size(width = adp(TASK_DIALOG_WIDTH_DP), height = adp(TASK_DIALOG_HEIGHT_DP)),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = adp(16), end = adp(16))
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
                        .size(
                            width = adp(TASK_DIALOG_ACTION_BUTTON_WIDTH_DP),
                            height = adp(TASK_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                        )
                        .clip(RoundedCornerShape(adp(25)))
                        .background(Color(0xFF666666))
                        .clickable(
                            enabled = name.isNotBlank(),
                            onClick = {
                                onSave(
                                    name.trim(),
                                    iconSvg,
                                    workMinutes.coerceAtLeast(1),
                                    breakMinutes.coerceAtLeast(1),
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
                            .size(
                                width = adp(TASK_DIALOG_ACTION_BUTTON_WIDTH_DP),
                                height = adp(TASK_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                            )
                            .clip(RoundedCornerShape(adp(25)))
                            .background(Color(0xFF666666))
                            .clickable(
                                enabled = name.isNotBlank(),
                                onClick = {
                                    onSave(
                                        name.trim(),
                                        iconSvg,
                                        workMinutes.coerceAtLeast(1),
                                        breakMinutes.coerceAtLeast(1),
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
                            .size(
                                width = adp(TASK_DIALOG_ACTION_BUTTON_WIDTH_DP),
                                height = adp(TASK_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                            )
                            .clip(RoundedCornerShape(adp(25)))
                            .background(SignatureRed)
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
            shape = RoundedCornerShape(adp(TASK_DIALOG_CORNER_DP)),
            modifier = Modifier
                .size(
                    width = adp(DELETE_CONFIRM_DIALOG_WIDTH_DP),
                    height = adp(DELETE_CONFIRM_DIALOG_HEIGHT_DP)
                ),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = adp(8))
                ) {
                    Spacer(modifier = Modifier.height(adp(10)))
                    Text(
                        text = "Do you want to delete the activity ?",
                        fontFamily = NType82FontFamily,
                        fontSize = asp(20),
                        color = PaperWhite,
                        modifier = Modifier.padding(start = adp(16), end = adp(16))
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(adp(8))) {
                    Box(
                        modifier = Modifier
                            .size(
                                width = adp(TASK_DIALOG_ACTION_BUTTON_WIDTH_DP),
                                height = adp(TASK_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                            )
                            .clip(RoundedCornerShape(adp(25)))
                            .background(Color(0xFF666666))
                            .clickable { showDeleteConfirmation = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No",
                            fontFamily = NType82FontFamily,
                            fontSize = asp(13),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(
                                width = adp(TASK_DIALOG_ACTION_BUTTON_WIDTH_DP),
                                height = adp(TASK_DIALOG_ACTION_BUTTON_HEIGHT_DP)
                            )
                            .clip(RoundedCornerShape(adp(25)))
                            .background(SignatureRed)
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
                            fontSize = asp(13),
                            color = PaperWhite,
                            textAlign = TextAlign.Center
                        )
                    }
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
private fun RestartIcon(
    size: Dp? = null,
    color: Color,
    modifier: Modifier = Modifier,
    rotation: Float = 0f
) {
    val iconSize = size ?: adp(32)
    Canvas(
        // The glyph's circle is centred in the canvas, so the layer's default centre pivot is
        // already the icon's own centre.
        modifier = modifier
            .size(iconSize)
            .graphicsLayer { rotationZ = rotation }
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
    modifier: Modifier = Modifier,
    highlightColor: Color = PaperWhite,
    // Read in the draw phase so the pulse never triggers recomposition of the buttons row.
    firstHighlight: () -> Float = { 0f },
    secondHighlight: () -> Float = { 0f }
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

        // Draw both triangles. At rest both highlights are 0, so lerp returns `color` unchanged.
        drawPath(firstTriangle, lerp(color, highlightColor, firstHighlight()))
        drawPath(secondTriangle, lerp(color, highlightColor, secondHighlight()))
    }
}

/** Peak blend toward the highlight colour, matching the reference's partial rather than full shift. */
private const val SKIP_HIGHLIGHT_PEAK = 0.65f

/**
 * A smooth 0 → 1 → 0 bump [width] wide centred on [centre], over a 0..1 timeline. Both triangles
 * derive their highlight from one progress this way, so their peaks and the overlap between them
 * stay fixed relative to each other.
 */
private fun highlightBump(progress: Float, centre: Float, width: Float): Float {
    val x = (progress - (centre - width / 2f)) / width
    return if (x <= 0f || x >= 1f) 0f else sin(PI * x).toFloat() * SKIP_HIGHLIGHT_PEAK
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
                onToggleFocusMode = {},
                onPillSwipeLeft = {},
                onPillSwipeRight = {},
                onMinutesDoubleTap = {},
                onMinutesScrollDrag = {},
                onResetAfterCompletion = {},
                onSetAodVisible = {}
            )
        }
    }
}