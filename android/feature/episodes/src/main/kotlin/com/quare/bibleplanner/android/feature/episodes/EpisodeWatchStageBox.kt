package com.quare.bibleplanner.android.feature.episodes

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private const val THIRDS = 3
private val controlsTimeout = 3.seconds
private val controlsScrim = Color.Black.copy(alpha = 0.5f)

/*
 * Why: the watch page's stage, the episode's picture with its controls over it. One tap shows or hides them, and they
 * hide by themselves a moment after the last touch while it plays; a double tap on the left or right third skips. A
 * card over the stage (loading, a failure, the end) brings its own buttons, so the controls and the bar step aside.
 * overlayModifier keeps what is touched or read clear of the cutout and the bars in full screen, while the scrims
 * still cover the whole picture. onPanelClick adds the episodes and transcript button, and onPanelDismiss, while that
 * panel is open, makes a tap on the stage close it rather than show the controls. Without controls (a tabletop fold,
 * whose controls lie on the flat half) the stage only plays.
 */
@Composable
internal fun EpisodeWatchStageBox(
    state: EpisodePlayerUiState.Loaded,
    isFullScreen: Boolean,
    hasControls: Boolean,
    controlsShownState: MutableState<Boolean>,
    onFullScreenToggle: () -> Unit,
    onPanelClick: (() -> Unit)?,
    onPanelDismiss: (() -> Unit)?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    overlayModifier: Modifier = Modifier,
) {
    var areControlsShown by controlsShownState
    // Why: every layout shares the shown state, so a stage without controls ignores what another left in it.
    val areControlsVisible = areControlsShown && hasControls
    // Why: the fraction a drag of the bar is at, shown as the time until the person lets go.
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    var lastTouch by remember { mutableIntStateOf(0) }
    val isCovered = state.isShowingStatusOverlay()
    val isTouchable = hasControls && !isCovered
    // Why: read at the tap, so a new lambda on each playback tick doesn't restart the gesture detection.
    val currentOnPanelDismiss by rememberUpdatedState(onPanelDismiss)
    // Why: TalkBack moves its focus without touching, so the controls it opened stay until it closes them.
    val isTouchExploring = rememberIsTouchExploring()
    LaunchedEffect(areControlsShown, lastTouch, state.status, scrubFraction != null, isTouchExploring) {
        val isPlaying = state.status == EpisodePlayerStatus.PLAYING
        if (areControlsShown && scrubFraction == null && isPlaying && !isTouchExploring) {
            delay(controlsTimeout)
            areControlsShown = false
        }
    }
    val onControlEvent = { event: EpisodePlayerUiEvent ->
        lastTouch++
        onEvent(event)
    }
    val showControlsLabel = stringResource(R.string.episode_player_show_controls)
    val closePanelLabel = stringResource(R.string.episode_player_close_panel)
    val hideControlsLabel = stringResource(R.string.episode_player_hide_controls)
    StageFrameBox(
        modifier = modifier
            .pointerInput(isTouchable) {
                if (isTouchable) {
                    detectTapGestures(
                        onTap = {
                            val dismissPanel = currentOnPanelDismiss
                            if (dismissPanel != null) {
                                dismissPanel()
                            } else {
                                areControlsShown = !areControlsShown
                                lastTouch++
                            }
                        },
                        onDoubleTap = { offset ->
                            val third = size.width / THIRDS
                            when {
                                offset.x < third -> onControlEvent(EpisodePlayerUiEvent.OnSkipBackwardClick)
                                offset.x > size.width - third -> onControlEvent(EpisodePlayerUiEvent.OnSkipForwardClick)
                                else -> areControlsShown = !areControlsShown
                            }
                        },
                    )
                }
            }.semantics {
                // Why: a screen reader can't tap the picture, so the stage itself offers to show or hide the controls.
                val dismissPanel = onPanelDismiss
                if (isTouchable && dismissPanel != null) {
                    onClick(label = closePanelLabel) {
                        dismissPanel()
                        true
                    }
                } else if (isTouchable) {
                    onClick(label = if (areControlsShown) hideControlsLabel else showControlsLabel) {
                        areControlsShown = !areControlsShown
                        true
                    }
                }
            },
    ) {
        if (!state.isAudioOnly) {
            EpisodeStageDisplay(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.matchParentSize(),
                overlayModifier = overlayModifier,
                // Why: the controls take the picture while they show, so the subtitle and the speaker wait under them.
                areCaptionsShown = !areControlsVisible,
                isPictureOnly = isCovered,
            )
        } else if (!isCovered && !areControlsVisible) {
            // Why: the controls and the cards draw their own buttons where "Back to video" sits.
            StageAudioOnlyContent(
                onBackToVideoClick = { onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = false)) },
            )
        }
        if (isCovered) {
            StageStatusOverlay(
                state = state,
                onEvent = onEvent,
                contentModifier = overlayModifier,
            )
            // Why: the card brings its own buttons, but the way out of the player, or of full screen, stays.
            StageIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                label = stringResource(
                    if (isFullScreen) {
                        R.string.episode_player_exit_full_screen
                    } else {
                        R.string.episode_player_minimize
                    },
                ),
                onClick = {
                    if (isFullScreen) onFullScreenToggle() else onEvent(EpisodePlayerUiEvent.OnCloseClick)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .then(overlayModifier)
                    .padding(6.dp),
            )
        } else {
            AnimatedVisibility(
                visible = areControlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(controlsScrim),
                ) {
                    Box(modifier = overlayModifier.fillMaxSize()) {
                        EpisodeStageControlsOverlay(
                            state = state,
                            isFullScreen = isFullScreen,
                            shownPosition = scrubFraction?.let { fraction -> state.duration * fraction.toDouble() }
                                ?: state.position,
                            onFullScreenToggle = {
                                lastTouch++
                                onFullScreenToggle()
                            },
                            onPanelClick = onPanelClick?.let { onClick ->
                                {
                                    areControlsShown = false
                                    onClick()
                                }
                            },
                            onEvent = onControlEvent,
                        )
                    }
                }
            }
            EpisodeStageProgressBar(
                state = state,
                isExpanded = areControlsVisible,
                onEvent = onControlEvent,
                onScrub = { fraction ->
                    scrubFraction = fraction
                    lastTouch++
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(
                        if (isFullScreen) {
                            // Why: with the panel open the stage no longer reaches the window's end, the panel does.
                            val sides = if (onPanelDismiss != null) {
                                WindowInsetsSides.Start + WindowInsetsSides.Bottom
                            } else {
                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                            }
                            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(sides))
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}

// Why: the stage's dark frame, the same while an episode loads, plays or has stopped.
@Composable
internal fun StageFrameBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clipToBounds()
            .background(stageBackground),
        content = content,
    )
}

// Why: TalkBack can be turned on or off while the player shows, so the stage follows it.
@Composable
private fun rememberIsTouchExploring(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var isTouchExploring by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { isEnabled ->
            isTouchExploring = isEnabled
        }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return isTouchExploring
}
