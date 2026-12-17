package com.quare.bibleplanner.android.feature.episodes

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.quare.bibleplanner.android.designsystem.layout.LocalRootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.rememberNavigationBarBottomPx
import com.quare.bibleplanner.android.designsystem.miniplayer.rootMiniPlayerBottomGap
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerDragModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeMiniPlayerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

// Why: settleFallback is as long as a new place takes to come back from the ViewModel, before the video settles back.
private const val HIDDEN_SCALE = 0.85f
private val settleFallback = 150.milliseconds
private val settleSpring = spring<Offset>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/*
 * Why: an episode goes on once its player closes, so its video stays a tap away over every screen of the root, as
 * YouTube's: dragged anywhere, it settles in the nearest corner of where it was heading, and flung past a side it docks
 * there as a small tab that brings it back. Its room ends above the tab bar, the rail and the gesture bar.
 */
@Composable
fun EpisodeMiniPlayerOverlay(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<EpisodeMiniPlayerViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    SideEffect { EpisodeMiniVideoPlacement.placement = uiState.placement }
    EpisodeMiniVideoOverlay(
        player = uiState.player,
        placement = uiState.placement,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@Composable
private fun EpisodeMiniVideoOverlay(
    player: EpisodeMiniPlayerUiModel?,
    placement: EpisodeMiniPlayerPlacement,
    onEvent: (EpisodeMiniPlayerUiEvent) -> Unit,
    modifier: Modifier,
) {
    val miniPlayerState = LocalRootMiniPlayerState.current
    val navigationBarBottomPx = rememberNavigationBarBottomPx()
    val density = LocalDensity.current
    val isRightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val topInsetPx = WindowInsets.safeDrawing.getTop(density).toFloat()
    val lastPlayer = remember { LastShownEpisode() }
    // Why: the session ends before the video leaves, and an emptied card would collapse while it goes.
    val shownPlayer = player?.also { lastPlayer.player = it } ?: lastPlayer.player
    val isVisible = player != null
    // Why: landing from the watch page, the stage already flew to this spot, so the video only takes its place.
    val enter = remember(isVisible) {
        if (isVisible && EpisodeMiniVideoArrival.consume()) {
            EnterTransition.None
        } else {
            fadeIn() + scaleIn(initialScale = HIDDEN_SCALE)
        }
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val rootWidthPx = constraints.maxWidth.toFloat()
        val rootHeightPx = constraints.maxHeight.toFloat()
        ReportEpisodeMiniVideoHeightEffect(
            isVisible = isVisible,
            placement = placement,
            // Why: the video is sized from the room beside the rail, so its height is too.
            roomWidth = maxWidth - with(density) { miniPlayerState.getStartClearancePx().toDp() },
        )
        val getArea = rememberUpdatedState {
            getMiniVideoArea(
                rootWidthPx = rootWidthPx,
                rootHeightPx = rootHeightPx,
                topInsetPx = topInsetPx,
                startClearancePx = miniPlayerState.getStartClearancePx(),
                baseInsetPx = miniPlayerState.getBaseInsetPx(navigationBarBottomPx()),
                isRightToLeft = isRightToLeft,
            )
        }
        AnimatedVisibility(
            visible = isVisible,
            modifier = Modifier.matchParentSize(),
            enter = enter,
            exit = fadeOut() + scaleOut(targetScale = HIDDEN_SCALE),
        ) {
            shownPlayer?.let { shown ->
                ExpressiveTheme {
                    EpisodeMiniVideoBox(
                        modifier = Modifier.graphicsLayer { alpha = if (EpisodeMiniVideoArrival.isFlying) 0f else 1f },
                        player = shown,
                        placement = placement,
                        isRightToLeft = isRightToLeft,
                        getArea = { getArea.value() },
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

/*
 * Why: the tabs' lists, the snackbar and the screens laid out above the mini player keep clear of the video only while
 * it rests in a bottom corner; at the top or docked it covers nothing they need to move for.
 */
@Composable
private fun ReportEpisodeMiniVideoHeightEffect(
    isVisible: Boolean,
    placement: EpisodeMiniPlayerPlacement,
    roomWidth: Dp,
) {
    val miniPlayerState = LocalRootMiniPlayerState.current
    val reporter = remember { Any() }
    val density = LocalDensity.current
    val coveredPx = if (isVisible && !placement.isDocked && !placement.corner.isTop) {
        with(density) {
            val videoHeight = EpisodeMiniVideoLayout.getWidth(roomWidth) / STAGE_ASPECT_RATIO
            (videoHeight + EpisodeMiniVideoLayout.verticalPadding * 2 + rootMiniPlayerBottomGap).toPx()
        }
    } else {
        0f
    }
    SideEffect {
        miniPlayerState.reportHeightPx(
            reporter = reporter,
            heightPx = coveredPx,
        )
    }
    DisposableEffect(miniPlayerState) {
        onDispose {
            miniPlayerState.reportHeightPx(
                reporter = reporter,
                heightPx = 0f,
            )
        }
    }
}

@Composable
private fun EpisodeMiniVideoBox(
    modifier: Modifier,
    player: EpisodeMiniPlayerUiModel,
    placement: EpisodeMiniPlayerPlacement,
    isRightToLeft: Boolean,
    getArea: () -> Rect,
    onEvent: (EpisodeMiniPlayerUiEvent) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnEvent by rememberUpdatedState(onEvent)
    // Why: how far the video is from its corner's spot, so it follows the finger and settles back from wherever it is.
    val dragOffset = remember {
        Animatable(
            initialValue = Offset.Zero,
            typeConverter = Offset.VectorConverter,
        )
    }
    val tabDragOffset = remember {
        Animatable(
            initialValue = Offset.Zero,
            typeConverter = Offset.VectorConverter,
        )
    }
    var shownPlacement by remember { mutableStateOf(placement) }
    var releaseVelocity by remember { mutableStateOf(Offset.Zero) }
    val pendingSettle = remember { PendingSettle() }
    val getVideoRect = { shown: EpisodeMiniPlayerPlacement ->
        with(EpisodeMiniVideoLayout) {
            density.getVideoRect(
                area = getArea(),
                placement = shown,
                isRightToLeft = isRightToLeft,
            )
        }
    }
    /*
     * Why: a new place moves the video's anchor; the offset takes the difference first, so it leaves from where it
     * was let go, the fling's speed carried into the settle.
     */
    LaunchedEffect(placement) {
        if (placement == shownPlacement) return@LaunchedEffect
        pendingSettle.job?.cancel()
        val shift = getVideoRect(shownPlacement).topLeft - getVideoRect(placement).topLeft
        shownPlacement = placement
        dragOffset.snapTo(dragOffset.value + shift)
        tabDragOffset.snapTo(Offset.Zero)
        dragOffset.animateTo(
            targetValue = Offset.Zero,
            animationSpec = settleSpring,
            initialVelocity = releaseVelocity,
        )
    }
    val sendDragEnd = { center: Offset, velocity: Offset ->
        val area = getArea()
        releaseVelocity = velocity
        currentOnEvent(
            EpisodeMiniPlayerUiEvent.OnDragEnd(
                EpisodeMiniPlayerDragModel(
                    centerX = center.x - area.left,
                    centerY = center.y - area.top,
                    velocityX = velocity.x,
                    velocityY = velocity.y,
                    areaWidth = area.width,
                    areaHeight = area.height,
                    videoWidth = getVideoRect(shownPlacement).width,
                    isRightToLeft = isRightToLeft,
                ),
            ),
        )
    }
    // Why: drawn and touched only within its room, so a docked video waiting past its side never covers the rail.
    Box(
        modifier = modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val area = getArea()
                val placeable = measurable.measure(
                    Constraints.fixed(
                        width = area.width.roundToInt().coerceAtLeast(0),
                        height = area.height.roundToInt().coerceAtLeast(0),
                    ),
                )
                layout(
                    width = constraints.maxWidth,
                    height = constraints.maxHeight,
                ) {
                    placeable.place(area.topLeft.round())
                }
            }.clipToBounds(),
    ) {
        val videoSize = with(density) { getVideoRect(shownPlacement).size.toDpSize() }
        EpisodeMiniPlayerCard(
            player = player,
            onEvent = onEvent,
            modifier = Modifier
                .align(AbsoluteAlignment.TopLeft)
                .absoluteOffset {
                    (getVideoRect(shownPlacement).topLeft - getArea().topLeft + dragOffset.value).round()
                }.size(videoSize)
                .pointerInput(
                    isRightToLeft,
                    density,
                ) {
                    detectMiniVideoDrag(
                        offset = dragOffset,
                        scope = scope,
                        onRelease = { dropped, velocity ->
                            val center = getVideoRect(shownPlacement).center + dropped
                            sendDragEnd(center, velocity)
                            /*
                             * Why: it waits where it was dropped for its new place, which re-anchors it, and only
                             * springs back to its spot if none comes (the drag ended where it began).
                             */
                            pendingSettle.job?.cancel()
                            pendingSettle.job = scope.launch {
                                delay(settleFallback)
                                dragOffset.animateTo(
                                    targetValue = Offset.Zero,
                                    animationSpec = settleSpring,
                                    initialVelocity = velocity,
                                )
                            }
                        },
                    )
                },
        )
        if (shownPlacement.isDocked) {
            EpisodeMiniDockButton(
                isOnLeft = getVideoRect(shownPlacement).right <= getArea().left,
                onClick = { currentOnEvent(EpisodeMiniPlayerUiEvent.OnDockedTabClick) },
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset {
                        val tab = with(EpisodeMiniVideoLayout) {
                            getDockTabRect(
                                area = getArea(),
                                video = getVideoRect(shownPlacement),
                            )
                        }
                        (tab.topLeft - getArea().topLeft + tabDragOffset.value).round()
                    }.pointerInput(
                        isRightToLeft,
                        density,
                    ) {
                        detectMiniVideoDrag(
                            offset = tabDragOffset,
                            scope = scope,
                            onRelease = { dropped, velocity ->
                                val area = getArea()
                                val video = getVideoRect(shownPlacement)
                                // Why: the tab stands for the video centered on the side's edge, half of it out.
                                val edgeX = if (video.right <= area.left) area.left else area.right
                                val center = Offset(
                                    x = edgeX,
                                    y = video.center.y,
                                ) + dropped
                                sendDragEnd(center, velocity)
                                scope.launch {
                                    tabDragOffset.animateTo(
                                        targetValue = Offset.Zero,
                                        animationSpec = settleSpring,
                                    )
                                }
                            },
                        )
                    },
            )
        }
    }
}

private suspend fun PointerInputScope.detectMiniVideoDrag(
    offset: Animatable<Offset, *>,
    scope: CoroutineScope,
    onRelease: (dropped: Offset, velocity: Offset) -> Unit,
) {
    val velocityTracker = VelocityTracker()
    var start = Offset.Zero
    // Why: the finger's travel, summed from the drag's own steps, as the card moves under it and its local positions with it.
    var dragged = Offset.Zero
    detectDragGestures(
        onDragStart = {
            velocityTracker.resetTracking()
            start = offset.value
            dragged = Offset.Zero
            scope.launch { offset.stop() }
        },
        onDragEnd = {
            // Why: a finger held still sends no moves, so the release adds where it rests or a stop would fling.
            velocityTracker.addPosition(
                timeMillis = SystemClock.uptimeMillis(),
                position = dragged,
            )
            val velocity = velocityTracker.calculateVelocity()
            onRelease(
                start + dragged,
                Offset(
                    x = velocity.x,
                    y = velocity.y,
                ),
            )
        },
        onDragCancel = { onRelease(start + dragged, Offset.Zero) },
    ) { change, dragAmount ->
        change.consume()
        dragged += dragAmount
        velocityTracker.addPosition(
            timeMillis = change.uptimeMillis,
            position = dragged,
        )
        scope.launch { offset.snapTo(start + dragged) }
    }
}

// Why: as YouTube's, a docked video leaves a small tab on its side's edge, pointing back in, that brings it back.
@Composable
private fun EpisodeMiniDockButton(
    isOnLeft: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val label = stringResource(R.string.episode_mini_player_show)
    val corner = EpisodeMiniVideoLayout.corner
    Surface(
        modifier = modifier
            .size(
                width = EpisodeMiniVideoLayout.dockTabWidth,
                height = EpisodeMiniVideoLayout.dockTabHeight,
            ).semantics { contentDescription = label },
        // Why: the rounded side is the one facing in, on the physical side it sits, whatever the language's direction.
        shape = if (isOnLeft) {
            AbsoluteRoundedCornerShape(
                topRight = corner,
                bottomRight = corner,
            )
        } else {
            AbsoluteRoundedCornerShape(
                topLeft = corner,
                bottomLeft = corner,
            )
        },
        color = stageBackground,
        contentColor = onStage,
        shadowElevation = 6.dp,
    ) {
        Box(
            modifier = Modifier.clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isOnLeft) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                contentDescription = null,
            )
        }
    }
}

// Why: a plain holder for the settle a drag let go may still need, which a new place cancels.
private class PendingSettle {
    var job: Job? = null
}

// Why: a plain holder, since the kept episode only feeds the exit animation and must not trigger a composition.
private class LastShownEpisode {
    var player: EpisodeMiniPlayerUiModel? = null
}
