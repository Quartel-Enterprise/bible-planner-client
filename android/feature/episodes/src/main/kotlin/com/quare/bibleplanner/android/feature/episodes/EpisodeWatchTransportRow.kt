package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.android.designsystem.player.LocalKeySkipRun
import com.quare.bibleplanner.android.designsystem.player.LocalSkipKeyHandler
import com.quare.bibleplanner.android.designsystem.player.SkipBubble
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.canSkip
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/*
 * Why: where the controls leave the video (audio only on a phone on its side, the half lying flat on a tabletop
 * fold), the bar is a real slider with the time on both ends. It follows a drag until the person lets go, so the
 * playback ticks don't pull it back.
 */
@Composable
internal fun EpisodeWatchSlider(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: a drag belongs to the episode it began on, so the next episode starts with the bar at its own position.
    var draggedSeconds by remember(state.bookId, state.episodeNumber) { mutableStateOf<Float?>(null) }
    val durationSeconds = state.duration
        .toDouble(DurationUnit.SECONDS)
        .toFloat()
        .coerceAtLeast(1f)
    val positionSeconds = state.position.toDouble(DurationUnit.SECONDS).toFloat()
    val shownSeconds = (draggedSeconds ?: positionSeconds).coerceIn(
        minimumValue = 0f,
        maximumValue = durationSeconds,
    )
    val shownPosition = shownSeconds.toDouble().seconds
    val positionLabel = stringResource(R.string.episode_player_position)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.Center) {
            Slider(
                value = shownSeconds / durationSeconds,
                enabled = state.status != EpisodePlayerStatus.FAILED,
                onValueChange = { fraction -> draggedSeconds = fraction * durationSeconds },
                onValueChangeFinished = {
                    draggedSeconds?.let { value -> onEvent(EpisodePlayerUiEvent.OnSeek(value.toDouble())) }
                    draggedSeconds = null
                },
                modifier = Modifier
                    .onPreviewKeyEvent(LocalSkipKeyHandler.current)
                    .semantics { contentDescription = positionLabel },
            )
            LocalKeySkipRun.current?.let { run ->
                SkipBubble(
                    run = run,
                    fraction = shownSeconds / durationSeconds,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                modifier = Modifier.weight(1f),
                text = shownPosition.toClockText(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.episode_player_remaining,
                    (state.duration - shownPosition).coerceAtLeast(Duration.ZERO).toClockText(),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/*
 * Why: subtitles, the skips around play, autoplay and the settings, as real buttons on the page rather than over the
 * video, whose own controls (autoplay's switch among them) don't show in these layouts.
 */
@Composable
internal fun EpisodeWatchTransportRow(
    state: EpisodePlayerUiState.Loaded,
    playButtonSize: Dp,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = state.status == EpisodePlayerStatus.PLAYING
    val canSkip = state.status.canSkip
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onEvent(EpisodePlayerUiEvent.OnSubtitlesToggle(!state.isSubtitlesEnabled)) }) {
            Icon(
                imageVector = getSubtitlesToggleIcon(state.isSubtitlesEnabled),
                contentDescription = stringResource(getSubtitlesToggleLabel(state.isSubtitlesEnabled)),
            )
        }
        EpisodeSkipButton(
            isForward = false,
            isEnabled = canSkip,
            label = stringResource(R.string.episode_player_skip_backward),
            color = MaterialTheme.colorScheme.onSurface,
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipBackwardClick) },
        )
        FilledIconButton(
            modifier = Modifier.size(playButtonSize),
            onClick = { onEvent(EpisodePlayerUiEvent.OnPlayPauseClick) },
        ) {
            if (state.status == EpisodePlayerStatus.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    modifier = Modifier.size(32.dp),
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.episode_player_pause else R.string.episode_player_play,
                    ),
                )
            }
        }
        EpisodeSkipButton(
            isForward = true,
            isEnabled = canSkip,
            label = stringResource(R.string.episode_player_skip_forward),
            color = MaterialTheme.colorScheme.onSurface,
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipForwardClick) },
        )
        val autoPlayLabel = stringResource(R.string.episode_player_autoplay)
        Switch(
            checked = state.isAutoPlayNextEnabled,
            onCheckedChange = { isEnabled -> onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled)) },
            thumbContent = {
                Icon(
                    imageVector = if (state.isAutoPlayNextEnabled) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            },
            modifier = Modifier.semantics { contentDescription = autoPlayLabel },
        )
        IconButton(onClick = { onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SETTINGS)) }) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.episode_player_settings),
            )
        }
    }
}
