package com.quare.bibleplanner.android.feature.episodes

import android.animation.ValueAnimator
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.quare.bibleplanner.android.designsystem.layout.LocalRootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.RootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.rememberNavigationBarBottomPx

private const val MINIMIZE_DURATION_MILLIS = 350
private const val STAGE_FADE_START = 0.8f
private val miniArtworkCorner = 8.dp
private val flingVelocityPerSecond = 1000.dp

/*
 * Why: the watch page shrinks into the mini player the same way whether its stage is dragged down, the system back
 * gesture (predictive back) pulls it or the minimize button closes it, so all three pop the route through the root's
 * NavDisplay and the pop transition, seeked by the gesture, drives the progress. The stage flies to the mini player's
 * artwork while the rest of the page fades, and the screen underneath shows through. Leaving forward (the reader, the
 * paywall) keeps the root's usual transition, as only this entry's pop sets isPopping. With animations removed in the
 * system settings, the page only fades.
 */
internal class EpisodeWatchMinimizeState {
    // Why: where MiniPlayerCard draws the episode's artwork, which the stage lands on.
    private val miniCardSidePadding = 16.dp
    private val miniCardMaxWidth = 640.dp
    private val miniCardOuterBottomPadding = 8.dp
    private val miniCardContentStart = 12.dp
    private val miniCardContentBottom = 8.dp
    private val miniRowHalfHeight = 24.dp
    private val miniArtworkHeight = 44.dp
    private val minimumTravel = 160.dp

    var isPopping by mutableStateOf(false)
    var isReducedMotion by mutableStateOf(false)
    var transitionProgress: () -> Float = { 0f }

    // Why: the stage's place and the screen's size, measured by the stage, so the drag knows how far it travels.
    var stageBounds by mutableStateOf(Rect.Zero)
    var rootWidthPx by mutableFloatStateOf(0f)
    var rootHeightPx by mutableFloatStateOf(0f)

    val progress: Float
        get() = if (isPopping) transitionProgress() else 0f

    val contentAlpha: Float
        get() = 1f - (progress * CONTENT_FADE_SPEED).coerceAtMost(1f)

    // Why: kept out of composition, as the transitions are read by the NavDisplay when the route is pushed or popped.
    fun createMetadata(): Map<String, Any> = NavDisplay.transitionSpec {
        createExpandTransition()
    } + NavDisplay.popTransitionSpec {
        createMinimizeTransition()
    } + NavDisplay.predictivePopTransitionSpec {
        createMinimizeTransition()
    }

    private fun createExpandTransition(): ContentTransform {
        val enter = if (isReducedMotion) {
            fadeIn(tween(EXPAND_DURATION_MILLIS))
        } else {
            fadeIn(tween(EXPAND_DURATION_MILLIS)) + slideInVertically(tween(EXPAND_DURATION_MILLIS)) { height ->
                height / EXPAND_OFFSET_DIVISOR
            }
        }
        return ContentTransform(
            targetContentEnter = enter,
            initialContentExit = createHoldExit(EXPAND_DURATION_MILLIS),
        )
    }

    private fun createMinimizeTransition(): ContentTransform {
        if (isReducedMotion) {
            return ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = fadeOut(tween(MINIMIZE_DURATION_MILLIS, easing = LinearEasing)),
            )
        }
        isPopping = true
        return ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = createHoldExit(MINIMIZE_DURATION_MILLIS),
        )
    }

    fun getTravelPx(
        density: Density,
        baseInsetPx: Float,
    ): Float {
        val target = getMiniArtworkRect(
            density = density,
            baseInsetPx = baseInsetPx,
        )
        return maxOf(target.top - stageBounds.top, with(density) { minimumTravel.toPx() })
    }

    fun getMiniArtworkRect(
        density: Density,
        baseInsetPx: Float,
    ): Rect = with(density) {
        val cardWidth = minOf(rootWidthPx - 2 * miniCardSidePadding.toPx(), miniCardMaxWidth.toPx())
        val left = (rootWidthPx - cardWidth) / 2 + miniCardContentStart.toPx()
        val artworkCenterY = rootHeightPx - baseInsetPx - miniCardOuterBottomPadding.toPx() -
            miniCardContentBottom.toPx() - miniRowHalfHeight.toPx()
        val height = miniArtworkHeight.toPx()
        Rect(
            left = left,
            top = artworkCenterY - height / 2,
            right = left + height * STAGE_ASPECT,
            bottom = artworkCenterY + height / 2,
        )
    }

    private companion object {
        const val EXPAND_DURATION_MILLIS = 300
        const val CONTENT_FADE_SPEED = 2.5f
        const val EXPAND_OFFSET_DIVISOR = 4
        const val STAGE_ASPECT = 16f / 9f
    }
}

// Why: the leaving page stays drawn for the whole transition, as its own content animates; it goes at the end.
private fun createHoldExit(durationMillis: Int): ExitTransition = fadeOut(
    animationSpec = tween(
        durationMillis = durationMillis,
        easing = { fraction -> if (fraction < 1f) 0f else 1f },
    ),
)

internal val LocalEpisodeWatchMinimize = staticCompositionLocalOf { EpisodeWatchMinimizeState() }

// Why: the entry's content follows its own exit, which the pop transition (or the gesture seeking it) drives.
@Composable
internal fun BindEpisodeWatchMinimizeEffect(state: EpisodeWatchMinimizeState) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val progress = transition.animateFloat(
        transitionSpec = { tween(MINIMIZE_DURATION_MILLIS, easing = LinearEasing) },
        label = "minimize",
    ) { enterExit -> if (enterExit == EnterExitState.PostExit) 1f else 0f }
    val isReducedMotion = rememberIsReducedMotion()
    SideEffect {
        state.transitionProgress = { progress.value }
        state.isReducedMotion = isReducedMotion
    }
    // Why: a cancelled back gesture leaves the page where it was, ready for a later push to leave it unchanged.
    val isSettledVisible = transition.currentState == EnterExitState.Visible &&
        transition.targetState == EnterExitState.Visible
    LaunchedEffect(isSettledVisible) {
        if (isSettledVisible) state.isPopping = false
    }
}

// Why: what is not the stage fades out first, so the stage lands on the mini player over the screen underneath.
@Composable
internal fun Modifier.episodeMinimizeFade(): Modifier {
    val state = LocalEpisodeWatchMinimize.current
    return graphicsLayer { alpha = state.contentAlpha }
}

// Why: a background that fades with the page, around a stage that does not.
@Composable
internal fun Modifier.episodeMinimizeBackground(color: Color): Modifier {
    val state = LocalEpisodeWatchMinimize.current
    return drawBehind {
        drawRect(
            color = color,
            alpha = state.contentAlpha,
        )
    }
}

@Composable
internal fun Modifier.episodeMinimizeStage(): Modifier {
    val state = LocalEpisodeWatchMinimize.current
    val baseInsetPx = rememberMiniPlayerBaseInsetPx()
    return onGloballyPositioned { coordinates ->
        val rootSize = coordinates.findRootCoordinates().size
        state.stageBounds = coordinates.boundsInRoot()
        state.rootWidthPx = rootSize.width.toFloat()
        state.rootHeightPx = rootSize.height.toFloat()
    }.graphicsLayer {
        val progress = state.progress
        val stage = state.stageBounds
        if (progress == 0f || stage.height == 0f) return@graphicsLayer
        val target = state.getMiniArtworkRect(
            density = this,
            baseInsetPx = baseInsetPx(),
        )
        val scale = lerp(
            start = 1f,
            stop = target.height / stage.height,
            fraction = progress,
        )
        transformOrigin = TransformOrigin(0f, 0f)
        scaleX = scale
        scaleY = scale
        translationX = lerp(
            start = 0f,
            stop = target.left - stage.left,
            fraction = progress,
        )
        translationY = lerp(
            start = 0f,
            stop = target.top - stage.top,
            fraction = progress,
        )
        alpha = 1f - ((progress - STAGE_FADE_START) / (1f - STAGE_FADE_START)).coerceIn(0f, 1f)
        // Why: divided by the scale, so the corners reach the artwork's once the stage is its size.
        shape = RoundedCornerShape(miniArtworkCorner.toPx() * progress / scale)
        clip = true
    }
}

/*
 * Why: dragging the stage down plays the back gesture's minimize under the finger, through the same dispatcher the
 * system gesture feeds. A fling or a drag past a third of the way minimizes; anything less springs back. Vertical only,
 * so the bar's scrubbing and the stage's taps keep their own gestures.
 */
@Composable
internal fun Modifier.episodeMinimizeDrag(): Modifier {
    val state = LocalEpisodeWatchMinimize.current
    val dispatcherOwner = LocalNavigationEventDispatcherOwner.current
    val input = remember { DirectNavigationEventInput() }
    DisposableEffect(dispatcherOwner, input) {
        val dispatcher = dispatcherOwner?.navigationEventDispatcher
        dispatcher?.addInput(input)
        onDispose { dispatcher?.removeInput(input) }
    }
    val baseInsetPx = rememberMiniPlayerBaseInsetPx()
    val density = LocalDensity.current
    val flingPx = with(density) { flingVelocityPerSecond.toPx() }
    return pointerInput(dispatcherOwner, input) {
        if (dispatcherOwner == null) return@pointerInput
        val gesture = MinimizeDragGesture(input)
        val velocityTracker = VelocityTracker()
        detectVerticalDragGestures(
            onDragStart = {
                gesture.reset()
                velocityTracker.resetTracking()
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                gesture.drag(
                    dragAmount = dragAmount,
                    travelPx = state.getTravelPx(
                        density = density,
                        baseInsetPx = baseInsetPx(),
                    ),
                    touchX = change.position.x,
                    touchY = change.position.y,
                )
            },
            onDragEnd = {
                gesture.end(
                    velocityY = velocityTracker.calculateVelocity().y,
                    flingPx = flingPx,
                )
            },
            onDragCancel = gesture::cancel,
        )
    }
}

// Why: a plain holder, since the drag's running total only feeds the dispatcher and must not trigger a composition.
private class MinimizeDragGesture(
    private val input: DirectNavigationEventInput,
) {
    private var draggedPx = 0f
    private var progress = 0f
    private var isStarted = false

    fun reset() {
        draggedPx = 0f
        progress = 0f
        isStarted = false
    }

    fun drag(
        dragAmount: Float,
        travelPx: Float,
        touchX: Float,
        touchY: Float,
    ) {
        draggedPx = (draggedPx + dragAmount).coerceAtLeast(0f)
        progress = (draggedPx / travelPx).coerceIn(0f, 1f)
        // Why: started on the first move down, so a drag up does nothing.
        if (!isStarted && progress == 0f) return
        val event = NavigationEvent(
            touchX = touchX.coerceAtLeast(0f),
            touchY = touchY.coerceAtLeast(0f),
            progress = progress,
            swipeEdge = NavigationEvent.EDGE_NONE,
        )
        if (isStarted) {
            input.backProgressed(event)
        } else {
            isStarted = true
            input.backStarted(event)
        }
    }

    fun end(
        velocityY: Float,
        flingPx: Float,
    ) {
        if (!isStarted) return
        val isFlungDown = velocityY > flingPx
        val isFlungUp = velocityY < -flingPx
        if (isFlungDown ||
            (!isFlungUp && progress > COMPLETE_PROGRESS)
        ) {
            input.backCompleted()
        } else {
            input.backCancelled()
        }
        isStarted = false
    }

    fun cancel() {
        if (isStarted) input.backCancelled()
        isStarted = false
    }

    private companion object {
        const val COMPLETE_PROGRESS = 0.35f
    }
}

// Why: where the mini player rests: on the main screen's tab bar when it shows underneath, else on the gesture bar.
@Composable
private fun rememberMiniPlayerBaseInsetPx(): () -> Float {
    val miniPlayerState: RootMiniPlayerState = LocalRootMiniPlayerState.current
    val navigationBarBottomPx = rememberNavigationBarBottomPx()
    return remember(miniPlayerState, navigationBarBottomPx) {
        { miniPlayerState.getBaseInsetPx(navigationBarBottomPx()) }
    }
}

// Why: "Remove animations" in the accessibility settings turns the animators off; the page then only fades.
@Composable
private fun rememberIsReducedMotion(): Boolean = remember { !ValueAnimator.areAnimatorsEnabled() }
