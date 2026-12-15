package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

private const val TAB_COUNT = 2
private const val SERIES_HEADER_KEY = "series_header"

/*
 * Why: on a wide window the series and the transcript share one column beside the stage, switched by two tabs. The
 * Transcript tab is the state's open transcript, so switching tabs counts as opening and closing it, as the narrow
 * page's button does. onCloseClick, when there is one, adds the close button of the panel over a full screen stage.
 */
@Composable
internal fun EpisodeWatchTabsPanel(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onCloseClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = !state.isTranscriptOpen,
                    onClick = { if (state.isTranscriptOpen) onEvent(EpisodePlayerUiEvent.OnTranscriptClose) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = 0,
                        count = TAB_COUNT,
                    ),
                ) {
                    Text(text = stringResource(R.string.episode_player_episodes))
                }
                SegmentedButton(
                    selected = state.isTranscriptOpen,
                    onClick = { if (!state.isTranscriptOpen) onEvent(EpisodePlayerUiEvent.OnTranscriptOpen) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = 1,
                        count = TAB_COUNT,
                    ),
                ) {
                    Text(text = stringResource(R.string.episode_player_transcript))
                }
            }
            onCloseClick?.let { onClose ->
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.episode_player_close_panel),
                    )
                }
            }
        }
        if (state.isTranscriptOpen) {
            EpisodeTranscriptList(
                lines = state.transcript,
                currentLineNumber = state.currentLineNumber,
                onEvent = onEvent,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
            )
        } else {
            EpisodeWatchEpisodesList(
                state = state,
                isHeaderShown = false,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// Why: the series' rows, scrolled on their own beside the stage or in the half under a tabletop hinge.
@Composable
internal fun EpisodeWatchEpisodesList(
    state: EpisodePlayerUiState.Loaded,
    isHeaderShown: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        episodeWatchSeriesItems(
            state = state,
            isHeaderShown = isHeaderShown,
            itemModifier = Modifier,
            rowModifier = Modifier.padding(horizontal = 8.dp),
            onEvent = onEvent,
        )
    }
}

// Why: the series' header and rows, for the page's list and the tabs' alike.
internal fun LazyListScope.episodeWatchSeriesItems(
    state: EpisodePlayerUiState.Loaded,
    isHeaderShown: Boolean,
    itemModifier: Modifier,
    rowModifier: Modifier,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    if (isHeaderShown) {
        item(key = SERIES_HEADER_KEY) {
            EpisodeWatchSeriesHeader(
                bookName = state.bookName,
                finishedCount = state.finishedCount,
                episodeCount = state.episodeCount,
                modifier = itemModifier.padding(bottom = 6.dp),
            )
        }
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
            modifier = rowModifier,
        )
    }
}
