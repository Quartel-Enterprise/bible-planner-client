package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

private const val STAGE_ASPECT_RATIO = 16f / 9f
private const val STAGE_MAX_HEIGHT_FRACTION = 0.6f
private val compactHeightMaxHeight = 480.dp
private val wideLayoutMinWidth = 600.dp
private val detailsMaxWidth = 680.dp
private const val DETAILS_KEY = "details"
private const val SERIES_HEADER_KEY = "series_header"

/*
 * Why: the watch page, the stage pinned under the status bar and the episode and its series scrolling beneath it. A
 * phone on its side, or the full screen button, shows only the stage; audio only has no video to fill the screen with.
 */
@Composable
internal fun EpisodePlayerContent(
    state: EpisodePlayerUiState,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    var isFullScreenRequested by rememberSaveable { mutableStateOf(false) }
    // Why: above the full-screen switch, so the controls stay as they were when the stage moves in or out of it.
    val stageControlsShownState = rememberSaveable { mutableStateOf(false) }
    /*
     * Why: full screen left while the window is on its side stays left until it isn't, so back and the button still
     * work where the rotation request is ignored (split screen, a free-form window).
     */
    var isSideFullScreenDismissed by rememberSaveable { mutableStateOf(false) }
    val orientation = rememberPlayerOrientation()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val loaded = state as? EpisodePlayerUiState.Loaded
        val isOnItsSide = maxWidth > maxHeight && maxHeight < compactHeightMaxHeight
        LaunchedEffect(isOnItsSide) {
            if (!isOnItsSide) isSideFullScreenDismissed = false
        }
        val isFullScreen = loaded?.isAudioOnly == false &&
            (isFullScreenRequested || (isOnItsSide && !isSideFullScreenDismissed))
        val onFullScreenToggle = {
            if (isFullScreen) {
                isFullScreenRequested = false
                isSideFullScreenDismissed = isOnItsSide
                orientation.exitFullScreen(isOnItsSide)
            } else {
                isFullScreenRequested = true
                orientation.enterFullScreen()
            }
        }
        /*
         * Why: audio only turned on from the gear, or an episode that stopped, has no video to fill the screen with, so
         * full screen is left and the phone gets its rotation back with it.
         */
        val canShowFullScreen = state !is EpisodePlayerUiState.Stopped && loaded?.isAudioOnly != true
        LaunchedEffect(canShowFullScreen) {
            if (!canShowFullScreen && isFullScreenRequested) {
                isFullScreenRequested = false
                orientation.exitFullScreen(isOnItsSide)
            }
        }
        // Why: back from a screen opened over full screen (the reader, the paywall), which gave the rotation back.
        LaunchedEffect(Unit) {
            if (isFullScreenRequested && canShowFullScreen) orientation.enterFullScreen()
        }
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = isFullScreen,
            onBackCompleted = onFullScreenToggle,
        )
        if (loaded != null && isFullScreen) {
            HiddenSystemBarsEffect()
            EpisodeWatchStageBox(
                state = loaded,
                isFullScreen = true,
                controlsShownState = stageControlsShownState,
                onFullScreenToggle = onFullScreenToggle,
                onEvent = onEvent,
                modifier = Modifier.fillMaxSize(),
                overlayModifier = Modifier.safeDrawingPadding(),
            )
        } else {
            LightStatusBarIconsEffect()
            WatchPageLayout(
                state = state,
                stageMaxWidth = maxHeight * STAGE_MAX_HEIGHT_FRACTION * STAGE_ASPECT_RATIO,
                isWide = maxWidth >= wideLayoutMinWidth,
                controlsShownState = stageControlsShownState,
                onFullScreenToggle = onFullScreenToggle,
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

// Why: the stage keeps at most part of the height, so a short window (a tablet on its side) still shows the episode.
@Composable
private fun WatchPageLayout(
    state: EpisodePlayerUiState,
    stageMaxWidth: Dp,
    isWide: Boolean,
    controlsShownState: MutableState<Boolean>,
    onFullScreenToggle: () -> Unit,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(stageBackground)
                .windowInsetsTopHeight(WindowInsets.statusBars),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(stageBackground),
            contentAlignment = Alignment.Center,
        ) {
            val stageModifier = Modifier
                .widthIn(max = stageMaxWidth)
                .fillMaxWidth()
                .aspectRatio(STAGE_ASPECT_RATIO)
            when (state) {
                EpisodePlayerUiState.Loading -> StageFrameBox(modifier = stageModifier) {
                    StageLoadingOverlay()
                    StageMinimizeButton(
                        onEvent = onEvent,
                        modifier = Modifier.padding(6.dp),
                    )
                }

                is EpisodePlayerUiState.Stopped -> StageFrameBox(modifier = stageModifier) {
                    StageStoppedOverlay(
                        title = state.title ?: stringResource(
                            R.string.episode_player_episode,
                            state.episodeNumber,
                        ),
                        onPlayClick = { onEvent(EpisodePlayerUiEvent.OnRetryClick) },
                    )
                    StageMinimizeButton(
                        onEvent = onEvent,
                        modifier = Modifier.padding(6.dp),
                    )
                }

                is EpisodePlayerUiState.Loaded -> EpisodeWatchStageBox(
                    state = state,
                    isFullScreen = false,
                    controlsShownState = controlsShownState,
                    onFullScreenToggle = onFullScreenToggle,
                    onEvent = onEvent,
                    modifier = stageModifier,
                )
            }
        }
        val loaded = state as? EpisodePlayerUiState.Loaded
        when {
            loaded == null -> Spacer(modifier = Modifier.weight(1f))

            loaded.isTranscriptOpen -> EpisodeWatchTranscriptPanel(
                lines = loaded.transcript,
                currentLineNumber = loaded.currentLineNumber,
                onEvent = onEvent,
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .navigationBarsPadding(),
            )

            else -> WatchPageList(
                state = loaded,
                isWide = isWide,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun ColumnScope.WatchPageList(
    state: EpisodePlayerUiState.Loaded,
    isWide: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues()
    // Why: a wide window keeps the text to a readable width under the stage, as a tablet held upright does.
    val itemModifier = Modifier
        .widthIn(max = if (isWide) detailsMaxWidth else Dp.Unspecified)
        .fillMaxWidth()
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            // Why: a phone on its side with audio only keeps the list clear of a side navigation bar and the cutout.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = navigationBarsPadding.calculateBottomPadding() + 16.dp,
        ),
    ) {
        item(key = DETAILS_KEY) {
            EpisodeWatchDetailsSection(
                state = state,
                onEvent = onEvent,
                modifier = itemModifier.padding(bottom = 20.dp),
            )
        }
        item(key = SERIES_HEADER_KEY) {
            EpisodeWatchSeriesHeader(
                bookName = state.bookName,
                finishedCount = state.finishedCount,
                episodeCount = state.episodeCount,
                modifier = itemModifier.padding(bottom = 6.dp),
            )
        }
        items(
            items = state.episodes,
            key = EpisodeRowUiModel::number,
        ) { row ->
            EpisodeWatchRow(
                row = row,
                bookName = state.bookName,
                isCurrent = row.number == state.episodeNumber,
                onClick = { onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(row.number)) },
                modifier = itemModifier.padding(horizontal = 12.dp),
            )
        }
    }
}
