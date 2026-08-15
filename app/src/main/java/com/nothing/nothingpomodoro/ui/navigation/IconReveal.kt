package com.nothing.nothingpomodoro.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.nothing.nothingpomodoro.ui.theme.Black
import kotlinx.coroutines.flow.first
import kotlin.math.min
import kotlin.math.pow

/** A Front Page icon that a full screen can be revealed from. */
enum class RevealTarget {
    DASHBOARD,
    SETTINGS
}

/** Runtime bounds of a Front Page icon — the single source of truth for a reveal's origin. */
@Stable
data class IconAnchor(
    val center: Offset,
    val size: Size
)

/** Front page recede. Deliberately gentle so the old screen drifts back rather than shrinking. */
private const val FRONT_MIN_SCALE = 0.94f
private const val FRONT_MIN_ALPHA = 0.78f

/** Clamp for the initial surface scale so the revealed screen always starts icon-sized. */
private const val MIN_START_SCALE = 0.05f
private const val MAX_START_SCALE = 0.2f

/** Higher values keep the expanding surface rounded for longer before its corners square off. */
private const val CORNER_SHARPEN_EXPONENT = 1.2f

/** The surface leaves the icon opaque, then the screen resolves inside it. */
private const val CONTENT_RAMP_START = 0.05f
private const val CONTENT_RAMP_END = 0.35f

/**
 * Physics rather than a fixed duration. A critically damped spring has no overshoot and, unlike a
 * long ease-out tail, it does not spend its final frames crawling by sub-pixel amounts — which is
 * what made the old tween look like it stalled just before it reached the icon. It also carries
 * velocity across an interruption, so reversing mid-flight stays continuous.
 */
private val IconRevealSpring: AnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Drives the icon-origin reveal. Only one target can be open at a time, so a single controller
 * covers every icon on the Front Page and one animation can never race another.
 */
@Stable
class IconRevealController internal constructor() {
    private val anchors = mutableStateMapOf<RevealTarget, IconAnchor>()

    var openTarget by mutableStateOf<RevealTarget?>(null)
        private set

    fun anchorFor(target: RevealTarget): IconAnchor? = anchors[target]

    fun updateAnchor(target: RevealTarget, anchor: IconAnchor) {
        anchors[target] = anchor
    }

    fun open(target: RevealTarget) {
        openTarget = target
    }

    fun close() {
        openTarget = null
    }

    internal companion object {
        /** Anchors are re-reported on layout, so only the open target has to survive recreation. */
        val Saver: Saver<IconRevealController, String> = Saver(
            save = { it.openTarget?.name.orEmpty() },
            restore = { saved ->
                IconRevealController().apply {
                    openTarget = saved.takeIf { it.isNotEmpty() }?.let(RevealTarget::valueOf)
                }
            }
        )
    }
}

@Composable
fun rememberIconRevealController(): IconRevealController =
    rememberSaveable(saver = IconRevealController.Saver) { IconRevealController() }

private fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

/** Smoothstep ramp controlling when the screen resolves inside the expanding surface. */
private fun contentRampFor(progress: Float): Float {
    val raw = ((progress - CONTENT_RAMP_START) / (CONTENT_RAMP_END - CONTENT_RAMP_START))
        .coerceIn(0f, 1f)
    return raw * raw * (3f - 2f * raw)
}

/**
 * Visible window of the revealed surface, expressed in the layer's own pre-scale coordinates.
 *
 * At rest it is a centred square, which becomes a circle once the fully rounded corners are applied
 * and the layer is scaled down onto the icon. As progress advances the window grows to the layer's
 * real aspect ratio and its corners square off. Because this only ever crops the surface, the
 * screen inside keeps its proportions exactly.
 */
private class MorphSurfaceShape(private val progress: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val shortestSide = min(size.width, size.height)
        val windowWidth = lerp(shortestSide, size.width, progress)
        val windowHeight = lerp(shortestSide, size.height, progress)
        val left = (size.width - windowWidth) / 2f
        val top = (size.height - windowHeight) / 2f

        val maxCorner = min(windowWidth, windowHeight) / 2f
        val corner = (maxCorner * (1f - progress).pow(CORNER_SHARPEN_EXPONENT))
            .coerceIn(0f, maxCorner)

        return Outline.Rounded(
            RoundRect(
                rect = Rect(left, top, left + windowWidth, top + windowHeight),
                cornerRadius = CornerRadius(corner, corner)
            )
        )
    }
}

/**
 * Hosts the Front Page and whichever screen is currently revealed from one of its icons.
 *
 * @param revealed emits the screen for a target. Called only while that target is on screen.
 */
@Composable
fun IconRevealHost(
    controller: IconRevealController,
    frontPage: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    revealed: @Composable (RevealTarget) -> Unit
) {
    // Both start settled rather than at zero, so a screen restored after a recreation such as a
    // rotation is simply already open instead of flashing at icon size and replaying the reveal.
    val progress = remember { Animatable(if (controller.openTarget != null) 1f else 0f) }
    // Trails openTarget: it survives the whole closing animation and only clears at the end.
    var visibleTarget by remember { mutableStateOf(controller.openTarget) }
    var overlayLaidOut by remember { mutableStateOf(false) }
    var isAnimating by remember { mutableStateOf(false) }

    val blockFrontInput = controller.openTarget != null || isAnimating
    val overlayInteractive =
        controller.openTarget != null && !isAnimating && progress.value >= 0.999f

    LaunchedEffect(controller.openTarget) {
        val target = controller.openTarget
        isAnimating = true

        // A re-open that interrupts a close already has a measured layer, so it simply reverses from
        // wherever the surface currently is instead of snapping back to the icon.
        if (target != null && visibleTarget != target) {
            progress.snapTo(0f)
            overlayLaidOut = false
            visibleTarget = target
            // Let the screen measure before the first animated frame so it cannot stutter.
            snapshotFlow { overlayLaidOut }.first { it }
            withFrameNanos { }
        }

        progress.animateTo(
            targetValue = if (target != null) 1f else 0f,
            animationSpec = IconRevealSpring
        )

        if (target == null) {
            visibleTarget = null
        }
        isAnimating = false
    }

    BackHandler(enabled = controller.openTarget != null) {
        controller.close()
    }

    Box(modifier = modifier.fillMaxSize()) {
        FrontPageLayer(
            progress = progress,
            blockInput = blockFrontInput,
            content = frontPage
        )

        // Only present while open or animating. Leaving it composed would keep the screen in hit
        // testing even when invisible, and a Scaffold surface would swallow front page taps
        // wherever the closed clip sits — which is directly on top of the icon it reveals from.
        visibleTarget?.let { target ->
            RevealLayer(
                progress = progress,
                anchor = controller.anchorFor(target),
                blockTouches = !overlayInteractive,
                onLaidOut = { overlayLaidOut = true }
            ) {
                revealed(target)
            }
        }
    }
}

/**
 * GPU layer for the front page. [Animatable] is read only inside [graphicsLayer] so the
 * heavy front-page tree is not recomposed every animation frame.
 *
 * The old screen recedes about its own centre, which is the layer being pushed away; only the
 * revealed screen is anchored to the icon.
 */
@Composable
private fun FrontPageLayer(
    progress: Animatable<Float, *>,
    blockInput: Boolean,
    content: @Composable () -> Unit
) {
    val blockInputState = rememberUpdatedState(blockInput)
    val frontBlockInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val t = progress.value.coerceIn(0f, 1f)
                val scale = lerp(1f, FRONT_MIN_SCALE, t)
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                alpha = lerp(1f, FRONT_MIN_ALPHA, t)
                // Fading a layer normally forces a full-screen offscreen buffer every frame.
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .then(
                if (blockInputState.value) {
                    Modifier.clickable(
                        interactionSource = frontBlockInteraction,
                        indication = null,
                        onClick = {}
                    )
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

/**
 * The revealed screen as a single surface that grows out of its icon.
 *
 * A uniform scale is applied around a [TransformOrigin] taken from the icon's runtime centre, and a
 * translation keeps the shrunken surface centred on that same point, so it collapses into the icon
 * rather than hanging off one corner of it. The clip window morphs from a circle to the full screen.
 */
@Composable
private fun RevealLayer(
    progress: Animatable<Float, *>,
    anchor: IconAnchor?,
    blockTouches: Boolean,
    onLaidOut: () -> Unit,
    content: @Composable () -> Unit
) {
    val blockTouchesState = rememberUpdatedState(blockTouches)
    val overlayBlockInteraction = remember { MutableInteractionSource() }
    val anchorState = rememberUpdatedState(anchor)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    onLaidOut()
                }
            }
            .graphicsLayer {
                val t = progress.value.coerceIn(0f, 1f)
                if (t >= 0.999f) {
                    scaleX = 1f
                    scaleY = 1f
                    translationX = 0f
                    translationY = 0f
                    clip = false
                    shape = RectangleShape
                    return@graphicsLayer
                }

                val width = size.width.coerceAtLeast(1f)
                val height = size.height.coerceAtLeast(1f)
                val icon = anchorState.value

                val pivotX = icon?.let { (it.center.x / width).coerceIn(0f, 1f) } ?: 0.5f
                val pivotY = icon?.let { (it.center.y / height).coerceIn(0f, 1f) } ?: 0.5f
                transformOrigin = TransformOrigin(pivotX, pivotY)

                val startScale = if (icon != null) {
                    maxOf(icon.size.width / width, icon.size.height / height)
                        .coerceIn(MIN_START_SCALE, MAX_START_SCALE)
                } else {
                    MIN_START_SCALE
                }

                // One factor for both axes: the screen can never stretch or squash.
                val scale = lerp(startScale, 1f, t)
                scaleX = scale
                scaleY = scale

                // Scaling about a pivot pins that point but leaves the surface centred at
                // pivot + (centre - pivot) * scale. This cancels that residual so the surface sits
                // on the icon at rest and drifts to the screen centre as it fills.
                translationX = (pivotX * width - width / 2f) * startScale * (1f - t)
                translationY = (pivotY * height - height / 2f) * startScale * (1f - t)

                shape = MorphSurfaceShape(t)
                clip = true
            }
            .then(
                if (blockTouchesState.value) {
                    Modifier.clickable(
                        interactionSource = overlayBlockInteraction,
                        indication = null,
                        onClick = {}
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Black)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentRampFor(progress.value.coerceIn(0f, 1f))
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
        ) {
            content()
        }
    }
}
