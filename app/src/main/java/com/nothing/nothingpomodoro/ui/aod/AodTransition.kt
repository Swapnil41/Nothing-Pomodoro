package com.nothing.nothingpomodoro.ui.aod

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.layout.asp
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.DotMatrixFontFamily
import com.nothing.nothingpomodoro.ui.theme.PaperWhite
import kotlinx.coroutines.flow.first

/** The front page barely moves: it is receding into the dark, not being thrown away. */
private const val FRONT_MIN_SCALE = 0.96f

/** The front page has faded out by this point, leaving the growing timer alone against black. */
private const val FRONT_FADE_END = 0.55f

/** The large timer takes over early, while it is still close to the size it grew from. */
private const val TIMER_RAMP_END = 0.3f

/** Never let a missing measurement collapse the timer to a speck. */
private const val MIN_START_SCALE = 0.2f

/**
 * One critically damped spring drives the whole transformation, so the exit is literally the entry
 * played backwards. It has no overshoot, and it carries velocity across an interruption, which is
 * what lets a touch during the entry reverse continuously instead of restarting.
 */
private val AodTransitionSpring: AnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

private fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Holds the reveal progress and the runtime bounds of the front page timer, which are the origin
 * the large timer grows out of.
 */
@Stable
class AodTransitionState internal constructor(startOpen: Boolean) {
    internal val progress = Animatable(if (startOpen) 1f else 0f)

    /** False while a transition is in flight. See [reportMinutesBounds]. */
    internal var idle by mutableStateOf(true)

    internal var timerBounds by mutableStateOf<Rect?>(null)
        private set

    private var minutesBounds: Rect? = null
    private var secondsBounds: Rect? = null

    /**
     * Reports where the front page timer sits. Measurements taken mid-transition are discarded:
     * the front page carries a scale then, so its reported bounds would drag the origin along
     * with it and the timer would appear to slide as it grew.
     */
    fun reportMinutesBounds(bounds: Rect) {
        if (!idle) return
        minutesBounds = bounds
        mergeBounds()
    }

    fun reportSecondsBounds(bounds: Rect) {
        if (!idle) return
        secondsBounds = bounds
        mergeBounds()
    }

    private fun mergeBounds() {
        val minutes = minutesBounds
        val seconds = secondsBounds
        timerBounds = when {
            minutes == null -> seconds
            seconds == null -> minutes
            else -> Rect(
                left = minOf(minutes.left, seconds.left),
                top = minOf(minutes.top, seconds.top),
                right = maxOf(minutes.right, seconds.right),
                bottom = maxOf(minutes.bottom, seconds.bottom)
            )
        }
    }
}

@Composable
fun rememberAodTransitionState(aodVisible: Boolean): AodTransitionState =
    remember { AodTransitionState(aodVisible) }

/**
 * Animates between the front page and the large AOD timer.
 *
 * [aodVisible] is the existing AOD flag used directly as the animation target, so every path that
 * already toggles it — inactivity, touch, the final three seconds, pause, completion — drives this
 * transition without any new triggers. A single [Animatable] means two transitions can never run
 * against each other.
 */
@Composable
fun AodTransitionHost(
    state: AodTransitionState,
    aodVisible: Boolean,
    minutesText: String,
    secondsText: String,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    frontPage: @Composable () -> Unit
) {
    // Trails aodVisible: the layer survives the whole closing animation and only leaves at the end.
    var layerVisible by remember { mutableStateOf(aodVisible) }
    var aodLaidOut by remember { mutableStateOf(false) }
    var barsHidden by remember { mutableStateOf(aodVisible) }

    LaunchedEffect(aodVisible) {
        // First composition with nothing to do. Returning keeps `idle` true so the front page can
        // report the timer bounds straight away.
        if (!aodVisible && state.progress.value == 0f) return@LaunchedEffect

        state.idle = false
        // Restoring the bars at the start of the exit, and hiding them only once the entry has
        // finished, means the front page's inset padding never changes while it is on screen.
        if (!aodVisible) barsHidden = false

        if (aodVisible && !layerVisible) {
            state.progress.snapTo(0f)
            aodLaidOut = false
            layerVisible = true
            // Wait for the large timer to measure: its natural bounds are half of the transform.
            snapshotFlow { aodLaidOut }.first { it }
            withFrameNanos { }
        }

        state.progress.animateTo(
            targetValue = if (aodVisible) 1f else 0f,
            animationSpec = AodTransitionSpring
        )

        if (aodVisible) barsHidden = true else layerVisible = false
        state.idle = true
    }

    AodSystemBarsEffect(hidden = barsHidden)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Black)
    ) {
        FrontPageLayer(progress = state.progress, content = frontPage)

        // Composed only while it has something to show, so it cannot intercept front page touches.
        if (layerVisible) {
            AodTimerLayer(
                progress = state.progress,
                origin = state.timerBounds,
                minutesText = minutesText,
                secondsText = secondsText,
                // Only the settled AOD takes touches; during the exit they belong to the front page.
                acceptsTouches = aodVisible,
                onExit = onExit,
                onMeasured = { aodLaidOut = true }
            )
        }
    }
}

/**
 * The front page recedes as a whole. [Animatable] is read only inside [graphicsLayer], so the heavy
 * front page tree is not recomposed on every animation frame.
 */
@Composable
private fun FrontPageLayer(
    progress: Animatable<Float, *>,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val t = progress.value.coerceIn(0f, 1f)
                val scale = lerp(1f, FRONT_MIN_SCALE, t)
                scaleX = scale
                scaleY = scale
                alpha = 1f - smoothstep(0f, FRONT_FADE_END, t)
                // Fading a layer normally forces a full-screen offscreen buffer every frame.
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
    ) {
        content()
    }
}

/**
 * The large timer, sized and placed onto the front page timer at rest and released to its own
 * centred size as progress rises. It is laid out once at full size and scaled by the GPU, so the
 * settled AOD is pixel exact and no glyph is re-rasterised mid-flight.
 */
@Composable
private fun AodTimerLayer(
    progress: Animatable<Float, *>,
    origin: Rect?,
    minutesText: String,
    secondsText: String,
    acceptsTouches: Boolean,
    onExit: () -> Unit,
    onMeasured: () -> Unit
) {
    var natural by remember { mutableStateOf<Rect?>(null) }
    val originState = rememberUpdatedState(origin)
    val exitState = rememberUpdatedState(onExit)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (acceptsTouches) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onTap = { exitState.value() })
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Measured outside the transform, so these stay the timer's untouched natural bounds.
        Box(
            modifier = Modifier.onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInRoot()
                if (bounds.width > 0f && bounds.height > 0f) {
                    natural = bounds
                    onMeasured()
                }
            }
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val t = progress.value.coerceIn(0f, 1f)
                    val from = originState.value
                    val to = natural

                    if (to == null || to.width <= 0f) {
                        // Not measured yet: stay invisible rather than flash at the wrong size.
                        alpha = 0f
                        return@graphicsLayer
                    }

                    val startScale = if (from != null && from.width > 0f) {
                        (from.width / to.width).coerceIn(MIN_START_SCALE, 1f)
                    } else {
                        MIN_START_SCALE
                    }

                    // One factor for both axes, so the digits can never stretch or squash.
                    val scale = lerp(startScale, 1f, t)
                    scaleX = scale
                    scaleY = scale

                    // Scaling happens about the centre, so this alone lands the shrunken block on
                    // the front page timer at rest and lets it drift to centre as it grows.
                    if (from != null) {
                        translationX = (from.center.x - to.center.x) * (1f - t)
                        translationY = (from.center.y - to.center.y) * (1f - t)
                    }

                    alpha = smoothstep(0f, TIMER_RAMP_END, t)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
            ) {
                AodTimerContent(minutesText = minutesText, secondsText = secondsText)
            }
        }
    }
}

/** The existing AOD timer, unchanged: two rows of fixed-width digits in the dot matrix face. */
@Composable
private fun AodTimerContent(
    minutesText: String,
    secondsText: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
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

/**
 * Hides the system bars for the settled AOD only. Toggling them mid-transition would change the
 * front page's inset padding while it is still visible, which reads as a layout jump.
 */
@Composable
private fun AodSystemBarsEffect(hidden: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window

    LaunchedEffect(hidden, window, view) {
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
            ?: return@LaunchedEffect
        if (hidden) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            WindowCompat.setDecorFitsSystemWindows(window, false)
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            WindowCompat.setDecorFitsSystemWindows(window, true)
        }
    }
}
