package com.quare.bibleplanner.wear.episodes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.PlayPauseStyle
import com.quare.bibleplanner.wear.component.PlaybackRowItem

@Composable
internal fun EpisodePlaybackRow(
    isPlaying: Boolean,
    playPauseStyle: PlayPauseStyle,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    PlaybackRowItem(
        isPlaying = isPlaying,
        playPauseStyle = playPauseStyle,
        backwardIcon = Icons.Default.Replay10,
        backwardDescription = stringResource(R.string.wear_episode_skip_backward),
        forwardIcon = Icons.Default.Forward10,
        forwardDescription = stringResource(R.string.wear_episode_skip_forward),
        onBackwardClick = { onEvent(WatchEpisodePlayerUiEvent.OnSkipBackwardClick) },
        onPlayPauseClick = { onEvent(WatchEpisodePlayerUiEvent.OnPlayPauseClick) },
        onForwardClick = { onEvent(WatchEpisodePlayerUiEvent.OnSkipForwardClick) },
    )
}
