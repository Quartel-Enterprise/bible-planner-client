package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerMode
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private const val STAGE_ASPECT_RATIO = 16f / 9f
private val wideLayoutMinWidth = 840.dp
private val compactHeightMaxHeight = 480.dp
private val columnMaxWidth = 560.dp
private val transcriptPanelWidth = 380.dp
private val contentPadding = 16.dp
private val fullScreenControlsTimeout = 3.seconds
private val fullScreenControlsScrim = Color.Black.copy(alpha = 0.35f)

@Composable
internal fun EpisodePlayerContent(
    state: EpisodePlayerUiState,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val loaded = state as? EpisodePlayerUiState.Loaded
        // Why: a phone on its side shows only the video, as a full screen player does.
        val isFullScreen = loaded?.mode == EpisodePlayerMode.VIDEO &&
            maxWidth > maxHeight &&
            maxHeight < compactHeightMaxHeight
        if (loaded != null && isFullScreen) {
            FullScreenPlayerLayout(
                state = loaded,
                onEvent = onEvent,
            )
        } else {
            // Why: a short window on its side puts the transcript beside the controls, which then never clip.
            val isCompactLandscape = maxWidth > maxHeight && maxHeight < compactHeightMaxHeight
            PlayerScaffold(
                state = state,
                isWide = maxWidth >= wideLayoutMinWidth || isCompactLandscape,
                onEvent = onEvent,
            )
        }
        loaded?.let { safeState ->
            EpisodePlayerSheetsContent(
                state = safeState,
                onEvent = onEvent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerScaffold(
    state: EpisodePlayerUiState,
    isWide: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    (state as? EpisodePlayerUiState.Loaded)?.let { loaded ->
                        Text(
                            text = stringResource(
                                R.string.episode_player_title,
                                loaded.bookName,
                                loaded.episodeNumber,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                },
                navigationIcon = { CloseButton(onEvent = onEvent) },
            )
        },
    ) { innerPadding ->
        val bodyModifier = Modifier
            .padding(innerPadding)
            .fillMaxSize()
        when (state) {
            EpisodePlayerUiState.Loading -> Box(
                modifier = bodyModifier,
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is EpisodePlayerUiState.Stopped -> StoppedEpisodeContent(
                state = state,
                onPlayClick = { onEvent(EpisodePlayerUiEvent.OnRetryClick) },
                modifier = bodyModifier,
            )

            is EpisodePlayerUiState.Loaded -> if (isWide) {
                WidePlayerLayout(
                    state = state,
                    onEvent = onEvent,
                    modifier = bodyModifier,
                )
            } else {
                NarrowPlayerLayout(
                    state = state,
                    onEvent = onEvent,
                    modifier = bodyModifier,
                )
            }
        }
    }
}

@Composable
private fun StoppedEpisodeContent(
    state: EpisodePlayerUiState.Stopped,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = 12.dp,
            alignment = Alignment.CenterVertically,
        ),
    ) {
        Text(
            text = state.title ?: stringResource(
                R.string.episode_player_episode,
                state.episodeNumber,
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = displaySerifFontFamily,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.episode_player_stopped),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onPlayClick) { Text(text = stringResource(R.string.episode_player_play)) }
    }
}

@Composable
private fun CloseButton(
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    IconButton(onClick = { onEvent(EpisodePlayerUiEvent.OnCloseClick) }) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.episode_player_close),
            tint = tint,
        )
    }
}

// Why: the video scrolls with its controls, while the transcript keeps the controls pinned below it.
@Composable
private fun NarrowPlayerLayout(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.mode == EpisodePlayerMode.VIDEO) {
            Column(
                modifier = Modifier
                    .widthIn(max = columnMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RoundedStageDisplay(
                    state = state,
                    onEvent = onEvent,
                )
                PlayerControlsSection(
                    state = state,
                    onEvent = onEvent,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = columnMaxWidth)
                    .fillMaxHeight()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EpisodeHeading(state = state)
                EpisodeModeToggle(
                    mode = state.mode,
                    onEvent = onEvent,
                )
                PodcastStatusCard(
                    state = state,
                    onEvent = onEvent,
                )
                EpisodeTranscriptList(
                    lines = state.transcript,
                    currentLineNumber = state.currentLineNumber,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f),
                )
                EpisodeProgressSlider(
                    state = state,
                    onEvent = onEvent,
                )
                EpisodePlaybackButtonsRow(
                    status = state.status,
                    onEvent = onEvent,
                )
                EpisodeSecondaryActionsRow(
                    state = state,
                    onEvent = onEvent,
                )
                UpNextCard(
                    state = state,
                    onEvent = onEvent,
                )
            }
        }
    }
}

// Why: on a wide window the player sits on the left and the transcript stays beside it in both modes.
@Composable
private fun WidePlayerLayout(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.mode == EpisodePlayerMode.VIDEO) {
                RoundedStageDisplay(
                    state = state,
                    onEvent = onEvent,
                )
            } else {
                PodcastStatusCard(
                    state = state,
                    onEvent = onEvent,
                )
            }
            PlayerControlsSection(
                state = state,
                onEvent = onEvent,
            )
        }
        EpisodeTranscriptList(
            lines = state.transcript,
            currentLineNumber = state.currentLineNumber,
            onEvent = onEvent,
            modifier = Modifier.widthIn(max = transcriptPanelWidth),
        )
    }
}

@Composable
private fun PlayerControlsSection(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    EpisodeModeToggle(
        mode = state.mode,
        onEvent = onEvent,
    )
    EpisodeHeading(state = state)
    EpisodeProgressSlider(
        state = state,
        onEvent = onEvent,
    )
    EpisodePlaybackButtonsRow(
        status = state.status,
        onEvent = onEvent,
    )
    EpisodeSecondaryActionsRow(
        state = state,
        onEvent = onEvent,
    )
    UpNextCard(
        state = state,
        onEvent = onEvent,
    )
}

@Composable
private fun UpNextCard(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    state.nextEpisode?.let { next ->
        EpisodeNextCard(
            next = next,
            bookName = state.bookName,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun RoundedStageDisplay(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    EpisodeStageDisplay(
        state = state,
        onEvent = onEvent,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(STAGE_ASPECT_RATIO)
            .clip(RoundedCornerShape(16.dp)),
    )
}

// Why: without the video, loading, a failure and the end of the episode still need the stage's card to show.
@Composable
private fun PodcastStatusCard(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    if (!state.isShowingStatusOverlay()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(stageBackground),
    ) {
        StageStatusOverlay(
            state = state,
            onEvent = onEvent,
        )
    }
}

/*
 * Why: the controls cover the video only for a moment after a tap, so the scene stays in view while it plays; a card
 * over the stage (loading, failure, end) brings its own buttons, so only the close button stays beside it.
 */
@Composable
private fun FullScreenPlayerLayout(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    var areControlsShown by remember { mutableStateOf(true) }
    var isScrubbing by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableIntStateOf(0) }
    val isShowingStatusOverlay = state.isShowingStatusOverlay()
    LaunchedEffect(areControlsShown, lastTouch, state.status, isScrubbing) {
        if (areControlsShown && !isScrubbing && state.status == EpisodePlayerStatus.PLAYING) {
            delay(fullScreenControlsTimeout)
            areControlsShown = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(stageBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                areControlsShown = !areControlsShown
                lastTouch++
            },
    ) {
        EpisodeStageDisplay(
            state = state,
            onEvent = onEvent,
            modifier = Modifier.fillMaxSize(),
            overlayModifier = Modifier.safeDrawingPadding(),
        )
        AnimatedVisibility(
            visible = areControlsShown || isShowingStatusOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .then(if (isShowingStatusOverlay) Modifier else Modifier.background(fullScreenControlsScrim))
                    .safeDrawingPadding(),
            ) {
                CloseButton(
                    onEvent = onEvent,
                    tint = onStage,
                )
                if (!isShowingStatusOverlay) {
                    EpisodePlaybackButtonsRow(
                        status = state.status,
                        onEvent = { event ->
                            lastTouch++
                            onEvent(event)
                        },
                        contentColor = onStage,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    EpisodeProgressSlider(
                        state = state,
                        onEvent = onEvent,
                        contentColor = onStage,
                        onScrubbingChange = { isDragging ->
                            isScrubbing = isDragging
                            lastTouch++
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                horizontal = 24.dp,
                                vertical = 8.dp,
                            ),
                    )
                }
            }
        }
    }
}
