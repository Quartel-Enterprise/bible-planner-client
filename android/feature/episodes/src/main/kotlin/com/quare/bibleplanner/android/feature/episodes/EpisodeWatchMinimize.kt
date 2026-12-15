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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.quare.bibleplanner.android.designsystem.layout.LocalRootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.RootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.rememberNavigationBarBottomPx
import com.quare.bibleplanner.android.designsystem.miniplayer.getMiniPlayerRowCenterYPx
import com.quare.bibleplanner.android.designsystem.miniplayer.getMiniPlayerRowStartPx
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import kotlin.math.abs

private const val MINIMIZE_DURATION_MILLIS = 350
private const val STAGE_FADE_START = 0.8f
private val miniArtworkCorner = 8.dp
private val flingVelocityPerSecond = 1000.dp
private val stageBarZone = 32.dp

/*
 * Why: the watch page shrinks into the mini player the same way whether its stage is dragged down, the system back
 * gesture (predictive back) pulls it or the minimize button closes it, so all three pop the route through the root's
 * NavDisplay and the pop transition, seeked by the gesture, drives the progress. The stage flies to the mini player's
 * artwork while the rest of the page fades, and the screen underneath shows through. Leaving forward (the reader, the
 * paywall) keeps the root's usual transition, as only this entry's pop sets isPopping. With animations removed in the
 * system settings, the page only fades.
 */
internal class EpisodeWatchMinimizeState {
    private val minimumTravel = 160.dp

    // Why: read when a transition starts, so a change of the setting while the page shows counts.
    private val isReducedMotion: Boolean
        get() = !ValueAnimator.areAnimatorsEnabled()

    var isPopping by mutableStateOf(false)
    var transitionProgress: () -> Float = { 0f }

    // Why: the stage's place and the screen's size, measured by the stage, so the drag knows how far it travels.
    var stageBounds by mutableStateOf(Rect.Zero)
    var rootWidthPx by mutableFloatStateOf(0f)
    var rootHeightPx by mutableFloatStateOf(0f)

    // Why: the root lays its screens and the mini player out between the window's side insets (AndroidAppRoot).
    var rootLeftInsetPx by mutableFloatStateOf(0f)
    var rootRightInsetPx by mutableFloatStateOf(0f)
    var isRightToLeft by mutableStateOf(false)

    val progress: Float
        get() = if (isPopping) transitionProgress() else 0f

    val contentAlpha: Float
        get() = 1f - (progress * CONTENT_FADE_SPEED).coerceAtMost(1f)

    fun createExpandTransition(): ContentTransform {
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

    fun createMinimizeTransition(): ContentTransform {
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

    // Why: the stage keeps its shape, as tall as the episode's artwork at the start of the mini player's row.
    fun getMiniArtworkRect(
        density: Density,
        baseInsetPx: Float,
    ): Rect = with(density) {
        getReportedArtworkRect(baseInsetPx = baseInsetPx)?.let { reported -> return@with reported }
        // Why: before the mini player has ever shown, the card's own layout says where its artwork will be.
        val contentWidthPx = rootWidthPx - rootLeftInsetPx - rootRightInsetPx
        val rowStartPx = getMiniPlayerRowStartPx(containerWidthPx = contentWidthPx)
        val centerY = getMiniPlayerRowCenterYPx(
            windowHeightPx = rootHeightPx,
            baseInsetPx = baseInsetPx,
        )
        val height = episodeMiniPlayerArtworkSize.toPx()
        val width = height * STAGE_ASPECT
        // Why: in a right-to-left language the card's row, and its artwork, start at its right edge.
        val left = if (isRightToLeft) {
            rootLeftInsetPx + contentWidthPx - rowStartPx - width
        } else {
            rootLeftInsetPx + rowStartPx
        }
        Rect(
            left = left,
            top = centerY - height / 2,
            right = left + width,
            bottom = centerY + height / 2,
        )
    }

    // Why: the card rests on the tab bar over the main screen and lower elsewhere; only its height moves with that.
    private fun getReportedArtworkRect(baseInsetPx: Float): Rect? {
        val reported = EpisodeMiniPlayerArtworkBounds.bounds ?: return null
        if (EpisodeMiniPlayerArtworkBounds.windowWidthPx != rootWidthPx) return null
        val height = reported.height
        val width = height * STAGE_ASPECT
        val centerY = reported.center.y - (baseInsetPx - EpisodeMiniPlayerArtworkBounds.baseInsetPx)
        val left = if (isRightToLeft) reported.right - width else reported.left
        return Rect(
            left = left,
            top = centerY - height / 2,
            right = left + width,
            bottom = centerY + height / 2,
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

/*
 * Why: one state per route while its page is composed. The NavDisplay builds a new NavEntry whenever the back stack
 * changes (a sheet over the page, say), so the transitions in its metadata look the state up when they run rather than
 * keep the one of the NavEntry they came with, and the page shares it.
 */
internal object EpisodeWatchMinimizeStates {
    private val states = mutableMapOf<EpisodePlayerNavRoute, EpisodeWatchMinimizeState>()

    fun get(route: EpisodePlayerNavRoute): EpisodeWatchMinimizeState = states.getOrPut(route) {
        EpisodeWatchMinimizeState()
    }

    fun remove(route: EpisodePlayerNavRoute) {
        states.remove(route)
    }

    fun createMetadata(route: EpisodePlayerNavRoute): Map<String, Any> = NavDisplay.transitionSpec {
        get(route).createExpandTransition()
    } + NavDisplay.popTransitionSpec {
        get(route).createMinimizeTransition()
    } + NavDisplay.predictivePopTransitionSpec {
        get(route).createMinimizeTransition()
    }
}

internal val LocalEpisodeWatchMinimize = staticCompositionLocalOf { EpisodeWatchMinimizeState() }

// Why: the entry's content follows its own exit, which the pop transition (or the gesture seeking it) drives.
@Composable
internal fun BindEpisodeWatchMinimizeEffect(state: EpisodeWatchMinimizeState) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val progress = transition.animateFloat(
        transitionSpec = { tween(MINIMIZE_DURATION_MILLIS, easing = LinearEasing) },
        label = "minimize",
    ) { enterExit -> if (enterExit == EnterExitState.PostExit) 1f else 0f }
    SideEffect {
        state.transitionProgress = { progress.value }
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
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val sideInsets = WindowInsets.safeDrawing
    val leftInsetPx = sideInsets
        .getLeft(
            density = density,
            layoutDirection = layoutDirection,
        ).toFloat()
    val rightInsetPx = sideInsets
        .getRight(
            density = density,
            layoutDirection = layoutDirection,
        ).toFloat()
    SideEffect {
        state.rootLeftInsetPx = leftInsetPx
        state.rootRightInsetPx = rightInsetPx
        state.isRightToLeft = layoutDirection == LayoutDirection.Rtl
    }
    return onGloballyPositioned { coordinates ->
        /*
         * Why: these bounds include the stage's own flight below, so measuring while it flies would move the target it
         * flies from on every frame, without end. The place it took off from is the one kept.
         */
        if (state.progress != 0f) return@onGloballyPositioned
        val rootSize = coordinates.findRootCoordinates().size
        // Why: not boundsInRoot, which a scrolled column clips, while the layer below moves the stage's whole size.
        state.stageBounds = Rect(
            offset = coordinates.positionInRoot(),
            size = coordinates.size.toSize(),
        )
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
        transformOrigin = TransformOrigin(
            pivotFractionX = 0f,
            pivotFractionY = 0f,
        )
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
 * system gesture feeds. A fling or a drag past a third of the way minimizes; anything less springs back. Only a drag
 * that starts down and above the bar, so the bar's scrubbing, a sideways swipe and the stage's taps keep their own.
 */
@Composable
internal fun Modifier.episodeMinimizeDrag(): Modifier {
    val state = LocalEpisodeWatchMinimize.current
    val dispatcherOwner = LocalNavigationEventDispatcherOwner.current
    val input = remember { DirectNavigationEventInput() }
    val gesture = remember(input) { MinimizeDragGesture(input) }
    DisposableEffect(dispatcherOwner, input) {
        val dispatcher = dispatcherOwner?.navigationEventDispatcher
        dispatcher?.addInput(input)
        onDispose {
            // Why: a stage that leaves mid-drag (full screen, a stopped episode) puts the page back first.
            gesture.cancel()
            dispatcher?.removeInput(input)
        }
    }
    val baseInsetPx by rememberUpdatedState(rememberMiniPlayerBaseInsetPx())
    val density by rememberUpdatedState(LocalDensity.current)
    val flingPx = with(density) { flingVelocityPerSecond.toPx() }
    val barZonePx = with(density) { stageBarZone.toPx() }
    // Why: the input is remembered for good, so the dispatcher and the entry's state are what restart the gesture.
    return pointerInput(
        key1 = dispatcherOwner,
        key2 = state,
    ) {
        if (dispatcherOwner == null) return@pointerInput
        val velocityTracker = VelocityTracker()
        /*
         * Why: the stage moving to another node mid-drag (the episode loading or stopping) cancels this block while
         * the effect above stays, so the page is put back here too rather than left halfway.
         */
        try {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Why: the bar along the stage's bottom scrubs, so a drag from there is its own.
                if (down.position.y > size.height - barZonePx) return@awaitEachGesture
                var isSideways = false
                val slopChange = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                    // Why: decided on the first move past the slop, so a drag starting sideways or up stays ignored.
                    if (!isSideways && overSlop.y > abs(overSlop.x)) change.consume() else isSideways = true
                } ?: return@awaitEachGesture
                gesture.reset()
                velocityTracker.resetTracking()
                // Why: once, as the target rises when the screen underneath composes, and progress must not jump.
                val travelPx = state.getTravelPx(
                    density = density,
                    baseInsetPx = baseInsetPx(),
                )
                val onDrag = { change: PointerInputChange ->
                    val dragAmount = change.position.y - change.previousPosition.y
                    change.consume()
                    velocityTracker.addPosition(
                        timeMillis = change.uptimeMillis,
                        position = change.position,
                    )
                    gesture.drag(
                        dragAmount = dragAmount,
                        travelPx = travelPx,
                        touchX = change.position.x,
                        touchY = change.position.y,
                    )
                }
                onDrag(slopChange)
                val isEnded = verticalDrag(
                    pointerId = slopChange.id,
                    onDrag = onDrag,
                )
                if (isEnded) {
                    gesture.end(
                        velocityY = velocityTracker.calculateVelocity().y,
                        flingPx = flingPx,
                    )
                } else {
                    gesture.cancel()
                }
            }
        } finally {
            gesture.cancel()
        }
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
internal fun rememberMiniPlayerBaseInsetPx(): () -> Float {
    val miniPlayerState: RootMiniPlayerState = LocalRootMiniPlayerState.current
    val navigationBarBottomPx = rememberNavigationBarBottomPx()
    return remember(miniPlayerState, navigationBarBottomPx) {
        { miniPlayerState.getBaseInsetPx(navigationBarBottomPx()) }
    }
}
