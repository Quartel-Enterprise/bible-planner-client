package com.quare.bibleplanner.android.feature.episodes

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.player.LocalKeySkipRun
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.canSkip
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val THIRDS = 3
private const val SKIP_SECONDS = 10
private val controlsTimeout = 3.seconds
private val skipFeedbackTimeout = 700.milliseconds
private val autoPlayFeedbackTimeout = 1500.milliseconds
private val controlsScrim = Color.Black.copy(alpha = 0.5f)
private val textShadow = Shadow(
    color = Color.Black.copy(alpha = 0.6f),
    blurRadius = 8f,
)
private val fullScreenBarInset = 16.dp

/*
 * Why: the watch page's stage, the episode's picture with its controls over it. One tap shows or hides them, and they
 * hide by themselves a moment after the last touch while it plays; a double tap on the left or right third skips 10
 * seconds, with "-10" or "+10" on its side, adding up while the taps go on. Full screen shows the bar only with the
 * controls or while a key skips, lifted off the screen's edge. A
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
    onTheaterModeToggle: (() -> Unit)?,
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
    var skipFeedback by remember { mutableStateOf<StageSkipFeedback?>(null) }
    var autoPlayFeedback by remember { mutableStateOf<StageAutoPlayFeedback?>(null) }
    LaunchedEffect(skipFeedback) {
        if (skipFeedback != null) {
            delay(skipFeedbackTimeout)
            skipFeedback = null
        }
    }
    LaunchedEffect(autoPlayFeedback) {
        if (autoPlayFeedback != null) {
            delay(autoPlayFeedbackTimeout)
            autoPlayFeedback = null
        }
    }
    val isCovered = state.isShowingStatusOverlay()
    val isTouchable = hasControls && !isCovered
    // Why: read at the tap, so a new lambda on each playback tick doesn't restart the gesture detection.
    val currentOnPanelDismiss by rememberUpdatedState(onPanelDismiss)
    val currentCanSkip by rememberUpdatedState(state.status.canSkip)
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
    /*
     * Why: a tap waits a double tap's time before it shows or hides the controls, so a second tap on a side third skips
     * instead, and every further quick tap there skips again, adding up as a video app does.
     */
    val tapScope = rememberCoroutineScope()
    var tapRun by remember { mutableStateOf<StageTapRun?>(null) }
    var pendingToggle by remember { mutableStateOf<Job?>(null) }
    val skip = { isForward: Boolean ->
        val previous = skipFeedback?.takeIf { it.isForward == isForward }?.seconds ?: 0
        skipFeedback = StageSkipFeedback(
            isForward = isForward,
            seconds = previous + SKIP_SECONDS,
            id = (skipFeedback?.id ?: 0) + 1,
        )
        onControlEvent(
            if (isForward) EpisodePlayerUiEvent.OnSkipForwardClick else EpisodePlayerUiEvent.OnSkipBackwardClick,
        )
    }
    val currentSkip by rememberUpdatedState(skip)
    val keySkipRun = LocalKeySkipRun.current
    LaunchedEffect(keySkipRun) {
        if (keySkipRun != null) lastTouch++
    }
    val showControlsLabel = stringResource(R.string.episode_player_show_controls)
    val closePanelLabel = stringResource(R.string.episode_player_close_panel)
    val hideControlsLabel = stringResource(R.string.episode_player_hide_controls)
    StageFrameBox(
        modifier = modifier
            .pointerInput(isTouchable) {
                if (isTouchable) {
                    awaitEachGesture {
                        awaitFirstDown()
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        up.consume()
                        val third = size.width / THIRDS
                        val isForward = when {
                            up.position.x < third -> false
                            up.position.x > size.width - third -> true
                            else -> null
                        }
                        val run = tapRun
                        val timeout = viewConfiguration.doubleTapTimeoutMillis
                        pendingToggle?.cancel()
                        if (isForward != null && currentCanSkip && run?.isForward == isForward &&
                            up.uptimeMillis - run.lastUptimeMillis < timeout
                        ) {
                            tapRun = StageTapRun(
                                isForward = isForward,
                                lastUptimeMillis = up.uptimeMillis,
                            )
                            currentSkip(isForward)
                        } else {
                            tapRun = isForward?.let { side ->
                                StageTapRun(
                                    isForward = side,
                                    lastUptimeMillis = up.uptimeMillis,
                                )
                            }
                            pendingToggle = tapScope.launch {
                                delay(timeout)
                                val dismissPanel = currentOnPanelDismiss
                                if (dismissPanel != null) {
                                    dismissPanel()
                                } else {
                                    areControlsShown = !areControlsShown
                                    lastTouch++
                                }
                            }
                        }
                    }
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
                            onTheaterModeToggle = onTheaterModeToggle?.let { onToggle ->
                                {
                                    lastTouch++
                                    onToggle()
                                }
                            },
                            onPanelClick = onPanelClick?.let { onClick ->
                                {
                                    areControlsShown = false
                                    onClick()
                                }
                            },
                            onAutoPlayToggle = {
                                val isEnabled = !state.isAutoPlayNextEnabled
                                autoPlayFeedback = StageAutoPlayFeedback(
                                    isEnabled = isEnabled,
                                    id = (autoPlayFeedback?.id ?: 0) + 1,
                                )
                                onControlEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled))
                            },
                            onEvent = onControlEvent,
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = !isFullScreen || areControlsVisible || keySkipRun != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomStart),
            ) {
                // Why: a stage without controls (tabletop) has the page's own slider, which shows the key's skip.
                CompositionLocalProvider(LocalKeySkipRun provides keySkipRun.takeIf { hasControls }) {
                    EpisodeStageProgressBar(
                        state = state,
                        isExpanded = areControlsVisible,
                        hasRoomBelow = isFullScreen,
                        onEvent = onControlEvent,
                        onScrub = { fraction ->
                            scrubFraction = fraction
                            lastTouch++
                        },
                        modifier = if (isFullScreen) {
                            // Why: with the panel open the stage no longer reaches the window's end, the panel does.
                            val sides = if (onPanelDismiss != null) {
                                WindowInsetsSides.Start + WindowInsetsSides.Bottom
                            } else {
                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                            }
                            Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(sides))
                                .padding(
                                    horizontal = fullScreenBarInset,
                                    vertical = fullScreenBarInset,
                                )
                        } else {
                            Modifier
                        },
                    )
                }
            }
            skipFeedback?.let { feedback ->
                StageSkipFeedbackLabel(
                    feedback = feedback,
                    modifier = Modifier.matchParentSize(),
                )
            }
            autoPlayFeedback?.let { feedback ->
                Text(
                    text = stringResource(
                        if (feedback.isEnabled) {
                            R.string.episode_player_autoplay_on
                        } else {
                            R.string.episode_player_autoplay_off
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall.copy(shadow = textShadow),
                    color = onStage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .then(overlayModifier)
                        .padding(top = if (isFullScreen) 76.dp else 60.dp),
                )
            }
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

// Why: "« -10" or "+10 »" in the middle of the third a double tap skipped on, as a video app shows it.
@Composable
private fun StageSkipFeedbackLabel(
    feedback: StageSkipFeedback,
    modifier: Modifier = Modifier,
) {
    // Why: the label goes on the side that was tapped, which a right-to-left layout would otherwise mirror.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = modifier.clearAndSetSemantics {}) {
            if (feedback.isForward) Spacer(modifier = Modifier.weight(2f))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!feedback.isForward) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardDoubleArrowLeft,
                        contentDescription = null,
                        tint = onStage,
                    )
                }
                Text(
                    text = if (feedback.isForward) "+${feedback.seconds}" else "-${feedback.seconds}",
                    style = MaterialTheme.typography.titleLarge.copy(shadow = textShadow),
                    fontWeight = FontWeight.Bold,
                    color = onStage,
                )
                if (feedback.isForward) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardDoubleArrowRight,
                        contentDescription = null,
                        tint = onStage,
                    )
                }
            }
            if (!feedback.isForward) Spacer(modifier = Modifier.weight(2f))
        }
    }
}
