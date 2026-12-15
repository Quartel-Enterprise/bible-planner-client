package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

private const val DETAILS_KEY = "details"
private const val SERIES_HEADER_KEY = "series_header"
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
            EpisodeWatchStageSlotBox(
                state = state,
                onFullScreenToggle = onFullScreenToggle,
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

// Why: the stage of every layout but full screen, which also stands in while the episode loads or has stopped.
@Composable
internal fun EpisodeWatchStageSlotBox(
    state: EpisodePlayerUiState,
    onFullScreenToggle: () -> Unit,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    hasControls: Boolean = true,
) {
    when (state) {
        EpisodePlayerUiState.Loading -> StageFrameBox(modifier = modifier) {
            StageLoadingOverlay()
            MinimizeButton(onEvent = onEvent)
        }

        is EpisodePlayerUiState.Stopped -> StageFrameBox(modifier = modifier) {
            StageStoppedOverlay(
                title = state.title ?: stringResource(
                    R.string.episode_player_episode,
                    state.episodeNumber,
                ),
                onPlayClick = { onEvent(EpisodePlayerUiEvent.OnRetryClick) },
            )
            MinimizeButton(onEvent = onEvent)
        }

        is EpisodePlayerUiState.Loaded -> EpisodeWatchStageBox(
            state = state,
            isFullScreen = false,
            hasControls = hasControls,
            onFullScreenToggle = onFullScreenToggle,
            onPanelClick = null,
            onPanelDismiss = null,
            onEvent = onEvent,
            modifier = modifier,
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
            .fillMaxWidth(),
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

@Composable
private fun BoxScope.MinimizeButton(onEvent: (EpisodePlayerUiEvent) -> Unit) {
    StageIconButton(
        icon = Icons.Rounded.KeyboardArrowDown,
        label = stringResource(R.string.episode_player_minimize),
        onClick = { onEvent(EpisodePlayerUiEvent.OnCloseClick) },
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(6.dp),
    )
}
