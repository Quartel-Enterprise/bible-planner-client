package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlin.time.Duration

private const val DISABLED_ALPHA = 0.38f
private const val SKIP_SECONDS_LABEL = "15"
private val playButtonBackground = stageSurface.copy(alpha = 0.6f)
private val playButtonSize = 56.dp
private val skipIconSize = 27.dp

/*
 * Why: the controls over the stage, as a video player's: minimize, subtitles and settings at the top, play with the
 * skips in the middle, the time and full screen at the bottom, above the progress bar the stage keeps drawing.
 */
@Composable
internal fun BoxScope.EpisodeStageControlsOverlay(
    state: EpisodePlayerUiState.Loaded,
    isFullScreen: Boolean,
    shownPosition: Duration,
    onFullScreenToggle: () -> Unit,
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
        } else {
            StageMinimizeButton(onEvent = onEvent)
        }
        Spacer(modifier = Modifier.weight(1f))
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
        SkipButton(
            isForward = false,
            isEnabled = canSkip,
            label = stringResource(R.string.episode_player_skip_backward),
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
        SkipButton(
            isForward = true,
            isEnabled = canSkip,
            label = stringResource(R.string.episode_player_skip_forward),
            onClick = { onEvent(EpisodePlayerUiEvent.OnSkipForwardClick) },
        )
    }
}

// Why: Material has no 15-second skip icon, so the circular arrow carries the seconds over it, mirrored forward.
@Composable
private fun SkipButton(
    isForward: Boolean,
    isEnabled: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val tint = if (isEnabled) onStage else onStage.copy(alpha = DISABLED_ALPHA)
    IconButton(
        enabled = isEnabled,
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .size(skipIconSize)
                    .scale(
                        scaleX = if (isForward) -1f else 1f,
                        scaleY = 1f,
                    ),
            )
            Text(
                text = SKIP_SECONDS_LABEL,
                color = tint,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clearAndSetSemantics {},
            )
        }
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
