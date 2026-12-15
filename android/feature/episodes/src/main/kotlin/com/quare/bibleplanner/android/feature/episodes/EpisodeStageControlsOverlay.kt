package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlin.time.Duration

private val playButtonBackground = stageSurface.copy(alpha = 0.6f)
private val playButtonSize = 56.dp

/*
 * Why: the controls over the stage, as a video player's: minimize, subtitles and settings at the top, play with the
 * skips in the middle, the time and full screen at the bottom, above the progress bar the stage keeps drawing. Full
 * screen leaves it at the top instead, beside the episode's title, and onPanelClick adds the button that opens the
 * episodes and the transcript beside a phone's full screen stage.
 */
@Composable
internal fun BoxScope.EpisodeStageControlsOverlay(
    state: EpisodePlayerUiState.Loaded,
    isFullScreen: Boolean,
    shownPosition: Duration,
    onFullScreenToggle: () -> Unit,
    onPanelClick: (() -> Unit)?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopStart)
            .fillMaxWidth()
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Why: in full screen the arrow leaves it, as on a covered stage, rather than closing the player.
        if (isFullScreen) {
            StageIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                label = stringResource(R.string.episode_player_exit_full_screen),
                onClick = onFullScreenToggle,
            )
            StageTitleColumn(
                state = state,
                modifier = Modifier.weight(1f),
            )
        } else {
            StageMinimizeButton(onEvent = onEvent)
            Spacer(modifier = Modifier.weight(1f))
        }
        StageIconButton(
            icon = if (state.isSubtitlesEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled,
            label = stringResource(
                if (state.isSubtitlesEnabled) {
                    R.string.episode_player_subtitles_on
                } else {
                    R.string.episode_player_subtitles_off
                },
            ),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSubtitlesToggle(!state.isSubtitlesEnabled)) },
        )
        StageIconButton(
            icon = Icons.Rounded.Settings,
            label = stringResource(R.string.episode_player_settings),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SETTINGS)) },
        )
    }
    StagePlaybackButtonsRow(
        status = state.status,
        onEvent = onEvent,
        modifier = Modifier.align(Alignment.Center),
    )
    Row(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 6.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(shownPosition.toClockText()) }
                withStyle(SpanStyle(color = stageMuted)) { append(" / ${state.duration.toClockText()}") }
            },
            style = MaterialTheme.typography.labelLarge,
            color = onStage,
            modifier = Modifier.weight(1f),
        )
        onPanelClick?.let { onClick ->
            StageIconButton(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                label = stringResource(R.string.episode_player_panel),
                onClick = onClick,
            )
        }
        // Why: audio only has no video to fill the screen with.
        if (!state.isAudioOnly) {
            StageIconButton(
                icon = if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                label = stringResource(
                    if (isFullScreen) R.string.episode_player_exit_full_screen else R.string.episode_player_full_screen,
                ),
                onClick = onFullScreenToggle,
            )
        }
    }
}

@Composable
private fun StagePlaybackButtonsRow(
    status: EpisodePlayerStatus,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = status == EpisodePlayerStatus.PLAYING
    val canSkip = status != EpisodePlayerStatus.FAILED && status != EpisodePlayerStatus.LOADING
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EpisodeSkipButton(
            isForward = false,
            isEnabled = canSkip,
            label = stringResource(R.string.episode_player_skip_backward),
            color = onStage,
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipBackwardClick) },
        )
        IconButton(
            modifier = Modifier
                .size(playButtonSize)
                .background(
                    color = playButtonBackground,
                    shape = CircleShape,
                ),
            onClick = { onEvent(EpisodePlayerUiEvent.OnPlayPauseClick) },
        ) {
            if (status == EpisodePlayerStatus.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 3.dp,
                    color = onStage,
                )
            } else {
                Icon(
                    modifier = Modifier.size(32.dp),
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.episode_player_pause else R.string.episode_player_play,
                    ),
                    tint = onStage,
                )
            }
        }
        EpisodeSkipButton(
            isForward = true,
            isEnabled = canSkip,
            label = stringResource(R.string.episode_player_skip_forward),
            color = onStage,
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipForwardClick) },
        )
    }
}

@Composable
internal fun StageMinimizeButton(
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    StageIconButton(
        icon = Icons.Rounded.KeyboardArrowDown,
        label = stringResource(R.string.episode_player_minimize),
        onClick = { onEvent(EpisodePlayerUiEvent.OnCloseClick) },
        modifier = modifier,
    )
}

@Composable
internal fun StageIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        modifier = modifier,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = onStage,
        )
    }
}

// Why: a full screen stage hides the page, so the episode's title and place in the series stay in view at its top.
@Composable
private fun StageTitleColumn(
    state: EpisodePlayerUiState.Loaded,
    modifier: Modifier = Modifier,
) {
    val episodeLabel = state.episodeCount?.let { count ->
        stringResource(
            R.string.episode_player_episode_of,
            state.episodeNumber,
            count,
        )
    } ?: stringResource(
        R.string.episode_player_episode,
        state.episodeNumber,
    )
    Column(modifier = modifier) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = onStage,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(
                R.string.episode_player_full_screen_subtitle,
                state.bookName,
                episodeLabel,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = stageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
