package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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

private const val DISABLED_ALPHA = 0.4f
private const val SWITCH_TRACK_ON_ALPHA = 0.55f
private const val SWITCH_TRACK_OFF_ALPHA = 0.3f
private val playButtonBackground = stageSurface.copy(alpha = 0.6f)
private val circleButtonBackground = stageSurface.copy(alpha = 0.45f)
private val switchKnobOff = Color(0xFF595959)
private val switchKnobOffset = 8.dp
private val playButtonSize = 56.dp
private val fullScreenBottomRowPadding = 44.dp

/*
 * Why: the controls over the stage, as a video player's: minimize, autoplay, subtitles and settings at the top, play
 * between the previous and next episodes in the middle, the time and full screen at the bottom, above the progress bar
 * the stage keeps drawing. Full screen leaves it at the top instead, beside the episode's title, lifts the bottom row
 * over the bar it raises, and onPanelClick adds the button that opens the episodes and the transcript beside a phone's
 * full screen stage. onTheaterModeToggle adds the theater mode's button where the page has two columns.
 */
@Composable
internal fun BoxScope.EpisodeStageControlsOverlay(
    state: EpisodePlayerUiState.Loaded,
    isFullScreen: Boolean,
    shownPosition: Duration,
    onFullScreenToggle: () -> Unit,
    onTheaterModeToggle: (() -> Unit)?,
    onPanelClick: (() -> Unit)?,
    onAutoPlayToggle: () -> Unit,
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
        StageAutoPlaySwitch(
            isOn = state.isAutoPlayNextEnabled,
            onClick = onAutoPlayToggle,
        )
        StageIconButton(
            icon = getSubtitlesToggleIcon(state.isSubtitlesEnabled),
            label = stringResource(getSubtitlesToggleLabel(state.isSubtitlesEnabled)),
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
        hasPrevious = state.hasPreviousEpisode,
        hasNext = state.nextEpisode != null,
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
                bottom = if (isFullScreen) fullScreenBottomRowPadding else 8.dp,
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
        onTheaterModeToggle?.let { onClick ->
            StageIconButton(
                icon = if (state.isTheaterModeEnabled) {
                    Icons.AutoMirrored.Outlined.ViewSidebar
                } else {
                    Icons.Rounded.Crop169
                },
                label = stringResource(
                    if (state.isTheaterModeEnabled) {
                        R.string.episode_player_default_view
                    } else {
                        R.string.episode_player_theater_mode
                    },
                ),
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

// Why: the previous one greys out on the series' first episode and the next one on its last, as a playlist's do.
@Composable
private fun StagePlaybackButtonsRow(
    status: EpisodePlayerStatus,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = status == EpisodePlayerStatus.PLAYING
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StageCircleIconButton(
            icon = Icons.Rounded.SkipPrevious,
            label = stringResource(R.string.episode_player_previous_episode),
            isEnabled = hasPrevious,
            onClick = { onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick) },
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
        StageCircleIconButton(
            icon = Icons.Rounded.SkipNext,
            label = stringResource(R.string.episode_player_next_episode),
            isEnabled = hasNext,
            onClick = { onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick) },
        )
    }
}

@Composable
private fun StageCircleIconButton(
    icon: ImageVector,
    label: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        enabled = isEnabled,
        onClick = onClick,
        modifier = Modifier.background(
            color = circleButtonBackground,
            shape = CircleShape,
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isEnabled) onStage else onStage.copy(alpha = DISABLED_ALPHA),
            modifier = Modifier.size(28.dp),
        )
    }
}

// Why: autoplay as a video app's switch at the top of the stage, its knob playing while it is on.
@Composable
private fun StageAutoPlaySwitch(
    isOn: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.episode_player_autoplay)
    val value = stringResource(if (isOn) R.string.episode_player_autoplay_on else R.string.episode_player_autoplay_off)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(
                value = isOn,
                role = Role.Switch,
                onValueChange = { onClick() },
            ).semantics {
                contentDescription = label
                stateDescription = value
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = 40.dp,
                    height = 16.dp,
                ).background(
                    color = onStage.copy(alpha = if (isOn) SWITCH_TRACK_ON_ALPHA else SWITCH_TRACK_OFF_ALPHA),
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .offset(x = if (isOn) switchKnobOffset else -switchKnobOffset)
                .size(24.dp)
                .background(
                    color = if (isOn) onStage else switchKnobOff,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isOn) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
                tint = if (isOn) Color.Black else onStage,
                modifier = Modifier.size(16.dp),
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

// Why: a full screen stage hides the page, so the episode's title and place in the series stay in view at its top.
@Composable
private fun StageTitleColumn(
    state: EpisodePlayerUiState.Loaded,
    modifier: Modifier = Modifier,
) {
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
                state.toEpisodeLabel(),
            ),
            style = MaterialTheme.typography.labelLarge,
            color = stageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
