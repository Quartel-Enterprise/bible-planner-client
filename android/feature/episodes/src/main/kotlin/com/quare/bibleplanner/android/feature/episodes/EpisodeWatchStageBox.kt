package com.quare.bibleplanner.android.feature.episodes

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
private val restingSubtitlePadding = 14.dp
private val raisedSubtitlePadding = 60.dp

/*
 * Why: the watch page's stage, the episode's picture with its controls over it. One tap shows or hides them, and they
 * hide by themselves a moment after the last touch while it plays; a double tap on the left or right third skips. A
 * card over the stage (loading, a failure, the end) brings its own buttons, so the controls and the bar step aside.
 */
@Composable
internal fun EpisodeWatchStageBox(
    state: EpisodePlayerUiState.Loaded,
    isFullScreen: Boolean,
    onFullScreenToggle: () -> Unit,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    overlayModifier: Modifier = Modifier,
) {
    var areControlsShown by rememberSaveable { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableIntStateOf(0) }
    val isCovered = state.isShowingStatusOverlay()
    // Why: TalkBack moves its focus without touching, so the controls it opened stay until it closes them.
    val isTouchExploring = rememberIsTouchExploring()
    LaunchedEffect(areControlsShown, lastTouch, state.status, isScrubbing) {
        val isPlaying = state.status == EpisodePlayerStatus.PLAYING
        if (areControlsShown && !isScrubbing && isPlaying && !isTouchExploring) {
            delay(controlsTimeout)
            areControlsShown = false
        }
    }
    val onControlEvent = { event: EpisodePlayerUiEvent ->
        lastTouch++
        onEvent(event)
    }
    val showControlsLabel = stringResource(R.string.episode_player_show_controls)
    StageFrameBox(
        modifier = modifier
            .pointerInput(isCovered) {
                if (!isCovered) {
                    detectTapGestures(
                        onTap = {
                            areControlsShown = !areControlsShown
                            lastTouch++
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
                // Why: a screen reader can't tap the picture, so the stage itself offers to show the controls.
                if (!isCovered && !areControlsShown) {
                    onClick(label = showControlsLabel) {
                        areControlsShown = true
                        true
                    }
                }
            },
    ) {
        if (state.isAudioOnly) {
            StageAudioOnlyContent(
                onBackToVideoClick = { onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = false)) },
            )
        } else {
            EpisodeStageDisplay(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.matchParentSize(),
                overlayModifier = overlayModifier,
                // Why: with the controls shown the subtitle rises above the time and full screen row.
                subtitleBottomPadding = if (areControlsShown) raisedSubtitlePadding else restingSubtitlePadding,
                isPictureOnly = isCovered,
            )
        }
        if (isCovered) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(overlayModifier),
            ) {
                StageStatusOverlay(
                    state = state,
                    onEvent = onEvent,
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
                        .padding(6.dp),
                )
            }
        } else {
            AnimatedVisibility(
                visible = areControlsShown,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(modifier = overlayModifier.fillMaxSize()) {
                    EpisodeStageControlsOverlay(
                        state = state,
                        isFullScreen = isFullScreen,
                        onFullScreenToggle = {
                            lastTouch++
                            onFullScreenToggle()
                        },
                        onEvent = onControlEvent,
                    )
                }
            }
            EpisodeStageProgressBar(
                state = state,
                isExpanded = areControlsShown,
                onEvent = onControlEvent,
                onScrubbingChange = { isDragging ->
                    isScrubbing = isDragging
                    lastTouch++
                },
                modifier = Modifier.align(Alignment.BottomStart),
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

@Composable
private fun rememberIsTouchExploring(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    }
}
