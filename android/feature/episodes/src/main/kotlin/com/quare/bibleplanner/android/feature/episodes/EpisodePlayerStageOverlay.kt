package com.quare.bibleplanner.android.feature.episodes

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private const val LOADING_SCRIM_ALPHA = 0.7f
private const val GRADIENT_SOLID_STOP = 0.3f
private const val GRADIENT_END_ALPHA = 0.4f
private const val OUTLINE_ALPHA = 0.4f
private val kickerIconSize = 16.dp

// Why: loading before the first frame, a failure and the end of the episode cover the stage with a card of their own.
// Why: nothing to skip in while the episode loads or after it failed.
internal val EpisodePlayerStatus.canSkip: Boolean
    get() = this != EpisodePlayerStatus.FAILED && this != EpisodePlayerStatus.LOADING

internal fun getSubtitlesToggleIcon(isEnabled: Boolean): ImageVector = if (isEnabled) {
    Icons.Rounded.ClosedCaption
} else {
    Icons.Rounded.ClosedCaptionDisabled
}

@StringRes
internal fun getSubtitlesToggleLabel(isEnabled: Boolean): Int = if (isEnabled) {
    R.string.episode_player_subtitles_on
} else {
    R.string.episode_player_subtitles_off
}

internal fun EpisodePlayerUiState.Loaded.isShowingStatusOverlay(): Boolean = status == EpisodePlayerStatus.FAILED ||
    status == EpisodePlayerStatus.ENDED ||
    (status == EpisodePlayerStatus.LOADING && frame == null)

// Why: loading, a failure and the end of the episode cover the stage, video or audio only, where the person looks.
@Composable
internal fun BoxScope.StageStatusOverlay(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    contentModifier: Modifier,
) {
    when (state.status) {
        EpisodePlayerStatus.LOADING -> if (state.frame == null) StageLoadingOverlay()

        EpisodePlayerStatus.FAILED -> FailureOverlay(
            failure = state.failure,
            contentModifier = contentModifier,
            onRetryClick = { onEvent(EpisodePlayerUiEvent.OnRetryClick) },
        )

        EpisodePlayerStatus.ENDED -> EndedOverlay(
            next = state.nextEpisode,
            countdownSeconds = state.countdownSeconds,
            contentModifier = contentModifier,
            onEvent = onEvent,
        )

        EpisodePlayerStatus.PLAYING, EpisodePlayerStatus.PAUSED -> Unit
    }
}

@Composable
internal fun BoxScope.StageLoadingOverlay() {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(stageSurface.copy(alpha = LOADING_SCRIM_ALPHA)),
    )
    Column(
        modifier = Modifier.align(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(color = stagePrimary)
        Text(
            text = stringResource(R.string.episode_player_loading),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = onStage,
        )
    }
}

// Why: the episode no longer plays, so the stage offers to play it again; title is null until the series loads.
@Composable
internal fun BoxScope.StageStoppedOverlay(
    title: String,
    onPlayClick: () -> Unit,
) {
    CenteredOverlayColumn {
        OverlayTitle(
            text = title,
            textAlign = TextAlign.Center,
        )
        OverlayBodyText(
            text = stringResource(R.string.episode_player_stopped),
            textAlign = TextAlign.Center,
        )
        StagePrimaryButton(
            text = stringResource(R.string.episode_player_play),
            icon = Icons.Rounded.PlayArrow,
            onClick = onPlayClick,
        )
    }
}

// Why: audio only draws no scene, so the stage says so and offers the video back where it would be.
@Composable
internal fun BoxScope.StageAudioOnlyContent(onBackToVideoClick: () -> Unit) {
    CenteredOverlayColumn {
        Icon(
            imageVector = Icons.Rounded.Headphones,
            contentDescription = null,
            tint = stagePrimary,
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = stringResource(R.string.episode_player_audio_only),
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            color = onStage,
        )
        StageOutlinedButton(
            text = stringResource(R.string.episode_player_back_to_video),
            onClick = onBackToVideoClick,
        )
    }
}

@Composable
private fun BoxScope.FailureOverlay(
    failure: EpisodeFailureModel?,
    contentModifier: Modifier,
    onRetryClick: () -> Unit,
) {
    val isOffline = failure == EpisodeFailureModel.NO_CONNECTION
    StartOverlayColumn(contentModifier = contentModifier) {
        OverlayKickerRow(
            text = stringResource(
                if (isOffline) R.string.episode_player_offline_title else R.string.episode_player_failed_title,
            ),
            icon = if (isOffline) Icons.Rounded.CloudOff else Icons.Rounded.ErrorOutline,
            color = stageMuted,
        )
        OverlayBodyText(
            text = stringResource(
                if (isOffline) R.string.episode_player_offline_body else R.string.episode_player_failed_body,
            ),
            textAlign = TextAlign.Start,
        )
        StagePrimaryButton(
            text = stringResource(R.string.episode_player_retry),
            icon = null,
            onClick = onRetryClick,
        )
    }
}

/*
 * Why: a free next episode plays on after a countdown the person can cancel; a locked one offers Pro and listening
 * again instead, and the last episode of the series only offers listening again. With "play the next one by itself"
 * off there is no countdown, so the next episode waits for a tap.
 */
@Composable
private fun BoxScope.EndedOverlay(
    next: EpisodeNextUiModel?,
    countdownSeconds: Int?,
    contentModifier: Modifier,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val onReplayClick = { onEvent(EpisodePlayerUiEvent.OnReplayClick) }
    val onNextClick = { onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick) }
    StartOverlayColumn(contentModifier = contentModifier) {
        if (next == null) {
            OverlayKickerRow(
                text = stringResource(R.string.episode_player_finished),
                icon = Icons.Rounded.CheckCircle,
                color = stageMuted,
            )
            StagePrimaryButton(
                text = stringResource(DesignSystemR.string.episode_listen_again),
                icon = null,
                onClick = onReplayClick,
            )
            return@StartOverlayColumn
        }
        OverlayKickerRow(
            text = when {
                next.isLocked -> stringResource(
                    R.string.episode_player_next_pro,
                    next.number,
                )

                countdownSeconds != null -> stringResource(
                    R.string.episode_player_next_countdown,
                    next.number,
                    countdownSeconds,
                )

                else -> stringResource(
                    R.string.episode_player_episode,
                    next.number,
                )
            },
            icon = if (next.isLocked) Icons.Rounded.Lock else Icons.Rounded.SkipNext,
            color = if (next.isLocked) stagePro else stageMuted,
        )
        OverlayTitle(
            text = stringResource(
                R.string.episode_player_next_title,
                next.title,
            ),
            textAlign = TextAlign.Start,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                next.isLocked -> {
                    StagePrimaryButton(
                        text = stringResource(R.string.episode_player_see_pro),
                        icon = null,
                        onClick = onNextClick,
                    )
                    StageOutlinedButton(
                        text = stringResource(DesignSystemR.string.episode_listen_again),
                        onClick = onReplayClick,
                    )
                }

                countdownSeconds != null -> {
                    StagePrimaryButton(
                        text = stringResource(R.string.episode_player_listen_now),
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onNextClick,
                    )
                    StageOutlinedButton(
                        text = stringResource(R.string.episode_player_cancel),
                        onClick = { onEvent(EpisodePlayerUiEvent.OnCountdownCancelClick) },
                    )
                }

                else -> {
                    StagePrimaryButton(
                        text = stringResource(R.string.episode_player_listen_now),
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onNextClick,
                    )
                    StageOutlinedButton(
                        text = stringResource(DesignSystemR.string.episode_listen_again),
                        onClick = onReplayClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.CenteredOverlayColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

// Why: the end and failure cards read from the left, over a gradient that keeps the scene visible on the right.
@Composable
private fun BoxScope.StartOverlayColumn(
    contentModifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.horizontalGradient(
                    GRADIENT_SOLID_STOP to stageSurface,
                    1f to stageSurface.copy(alpha = GRADIENT_END_ALPHA),
                ),
            ),
    )
    Column(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .then(contentModifier)
            .fillMaxHeight()
            .padding(
                start = 20.dp,
                end = 16.dp,
                // Why: the way out of the player sits at the top start of the stage, above the card.
                top = 40.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(
            space = 10.dp,
            alignment = Alignment.CenterVertically,
        ),
        content = content,
    )
}

@Composable
private fun OverlayKickerRow(
    text: String,
    icon: ImageVector,
    color: Color,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(kickerIconSize),
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun OverlayTitle(
    text: String,
    textAlign: TextAlign,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = displaySerifFontFamily,
        fontWeight = FontWeight.SemiBold,
        color = onStage,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun OverlayBodyText(
    text: String,
    textAlign: TextAlign,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = stageMuted,
        textAlign = textAlign,
    )
}

@Composable
private fun StagePrimaryButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = stagePrimary,
            contentColor = onStagePrimary,
        ),
    ) {
        icon?.let { safeIcon ->
            Icon(
                imageVector = safeIcon,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp),
            )
        }
        Text(text = text)
    }
}

@Composable
private fun StageOutlinedButton(
    text: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(
            width = 1.dp,
            color = onStage.copy(alpha = OUTLINE_ALPHA),
        ),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = onStage),
    ) {
        Text(text = text)
    }
}
