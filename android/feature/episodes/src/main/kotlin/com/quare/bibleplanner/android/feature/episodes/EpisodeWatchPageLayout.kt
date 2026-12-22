package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState

private const val DETAILS_KEY = "details"
private val detailsMaxWidth = 680.dp

/*
 * Why: the watch page in one column, the stage pinned under the status bar and the episode and its series scrolling
 * beneath it. A phone, a tablet held upright and an unfolded book held upright all use it; on a wide one the text keeps
 * to a readable width under the edge-to-edge stage. The stage keeps at most part of the height, so a short window still
 * shows the episode.
 */
@Composable
internal fun EpisodeWatchPageLayout(
    state: EpisodePlayerUiState,
    stageModifier: Modifier,
    isWide: Boolean,
    onFullScreenToggle: () -> Unit,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        EpisodeWatchStatusBarSpacer()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // Why: over the list, which the stage crosses on its way down to the mini player.
                .zIndex(1f)
                .episodeMinimizeBackground(stageBackground),
            contentAlignment = Alignment.Center,
        ) {
            EpisodeWatchStageSlotBox(
                state = state,
                onFullScreenToggle = onFullScreenToggle,
                controlsShownState = controlsShownState,
                onEvent = onEvent,
                modifier = stageModifier,
            )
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
                    .episodeMinimizeFade()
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

// Why: the stage's dark band goes on behind the status bar, where the stage reaches the top of the window.
@Composable
internal fun EpisodeWatchStatusBarSpacer() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .episodeMinimizeBackground(stageBackground)
            .windowInsetsTopHeight(WindowInsets.statusBars),
    )
}

// Why: the stage of every layout but full screen, which also stands in while the episode loads or has stopped.
@Composable
internal fun EpisodeWatchStageSlotBox(
    state: EpisodePlayerUiState,
    onFullScreenToggle: () -> Unit,
    controlsShownState: MutableState<Boolean>,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    hasControls: Boolean = true,
    isMinimizeDraggable: Boolean = true,
    onTheaterModeToggle: (() -> Unit)? = null,
) {
    // Why: a scrolling column keeps a downward drag for scrolling back up; back and the chevron still minimize there.
    val dragModifier = if (isMinimizeDraggable) Modifier.episodeMinimizeDrag() else Modifier
    // Why: every layout but full screen, whose stage is the whole window, shrinks into the mini player from here.
    val minimizingModifier = dragModifier
        .episodeMinimizeStage()
        .then(modifier)
    // Why: a stopped episode leaves no mini player to land on, so its stage fades with the page.
    val stoppedModifier = dragModifier
        .episodeMinimizeFade()
        .then(modifier)
    when (state) {
        is EpisodePlayerUiState.Loading -> StageFrameBox(modifier = minimizingModifier) {
            StageLoadingOverlay()
            StageMinimizeButton(
                onEvent = onEvent,
                modifier = Modifier.padding(6.dp),
            )
        }

        is EpisodePlayerUiState.Stopped -> StageFrameBox(modifier = stoppedModifier) {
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
            hasControls = hasControls,
            onFullScreenToggle = onFullScreenToggle,
            controlsShownState = controlsShownState,
            onTheaterModeToggle = onTheaterModeToggle,
            onPanelClick = null,
            onPanelDismiss = null,
            onEvent = onEvent,
            modifier = minimizingModifier,
        )
    }
}

@Composable
private fun ColumnScope.WatchPageList(
    state: EpisodePlayerUiState.Loaded,
    isWide: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues()
    val itemModifier = Modifier
        .widthIn(max = if (isWide) detailsMaxWidth else Dp.Unspecified)
        .fillMaxWidth()
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .episodeMinimizeFade()
            // Why: a window on its side (split screen) keeps the list clear of a side navigation bar and the cutout.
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
                spacing = 14.dp,
                onEvent = onEvent,
                modifier = itemModifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 20.dp,
                ),
            )
        }
        episodeWatchSeriesItems(
            state = state,
            isHeaderShown = true,
            itemModifier = itemModifier,
            rowModifier = itemModifier.padding(horizontal = 12.dp),
            onEvent = onEvent,
        )
    }
}
