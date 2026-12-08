package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

// Why: loading before the first frame, a failure and the end of the episode cover the stage with a card of their own.
internal fun EpisodePlayerUiState.Loaded.isShowingStatusOverlay(): Boolean = status == EpisodePlayerStatus.FAILED ||
    status == EpisodePlayerStatus.ENDED ||
    (status == EpisodePlayerStatus.LOADING && frame == null)

// Why: loading, a failure and the end of the episode cover the stage, in either mode, where the person looks.
@Composable
internal fun BoxScope.StageStatusOverlay(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    when (state.status) {
        EpisodePlayerStatus.LOADING -> if (state.frame == null) {
            StageScrimBox()
            OverlayColumn {
                CircularProgressIndicator(color = onStage)
                OverlayBodyText(text = stringResource(R.string.episode_player_loading))
            }
        }

        EpisodePlayerStatus.FAILED -> {
            StageScrimBox()
            FailureOverlay(
                failure = state.failure,
                onRetryClick = { onEvent(EpisodePlayerUiEvent.OnRetryClick) },
            )
        }

        EpisodePlayerStatus.ENDED -> {
            StageScrimBox()
            EndedOverlay(
                next = state.nextEpisode,
                countdownSeconds = state.countdownSeconds,
                onEvent = onEvent,
            )
        }

        EpisodePlayerStatus.PLAYING, EpisodePlayerStatus.PAUSED -> Unit
    }
}

@Composable
private fun BoxScope.FailureOverlay(
    failure: EpisodeFailureModel?,
    onRetryClick: () -> Unit,
) {
    val isOffline = failure == EpisodeFailureModel.NO_CONNECTION
    OverlayColumn {
        OverlayTitle(
            text = stringResource(
                if (isOffline) R.string.episode_player_offline_title else R.string.episode_player_failed_title,
            ),
        )
        OverlayBodyText(
            text = stringResource(
                if (isOffline) R.string.episode_player_offline_body else R.string.episode_player_failed_body,
            ),
        )
        Button(onClick = onRetryClick) { Text(text = stringResource(R.string.episode_player_retry)) }
    }
}

/*
 * Why: a free next episode plays on after a countdown the person can cancel; a locked one offers Pro and listening
 * again instead, and the last episode of the series only offers listening again.
 */
@Composable
private fun BoxScope.EndedOverlay(
    next: EpisodeNextUiModel?,
    countdownSeconds: Int?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val onReplayClick = { onEvent(EpisodePlayerUiEvent.OnReplayClick) }
    val onNextClick = { onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick) }
    OverlayColumn {
        if (next == null) {
            OverlayTitle(text = stringResource(R.string.episode_player_finished))
            OverlayButtonsRow(
                primaryText = stringResource(DesignSystemR.string.episode_listen_again),
                onPrimaryClick = onReplayClick,
                secondaryText = null,
                onSecondaryClick = onReplayClick,
            )
            return@OverlayColumn
        }
        OverlayKickerText(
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
        )
        OverlayTitle(
            text = stringResource(
                R.string.episode_player_next_title,
                next.title,
            ),
        )
        when {
            next.isLocked -> OverlayButtonsRow(
                primaryText = stringResource(R.string.episode_player_see_pro),
                onPrimaryClick = onNextClick,
                secondaryText = stringResource(DesignSystemR.string.episode_listen_again),
                onSecondaryClick = onReplayClick,
            )

            countdownSeconds != null -> OverlayButtonsRow(
                primaryText = stringResource(R.string.episode_player_listen_now),
                onPrimaryClick = onNextClick,
                secondaryText = stringResource(R.string.episode_player_cancel),
                onSecondaryClick = { onEvent(EpisodePlayerUiEvent.OnCountdownCancelClick) },
            )

            else -> OverlayButtonsRow(
                primaryText = stringResource(R.string.episode_player_listen_now),
                onPrimaryClick = onNextClick,
                secondaryText = stringResource(DesignSystemR.string.episode_listen_again),
                onSecondaryClick = onReplayClick,
            )
        }
    }
}

@Composable
private fun BoxScope.OverlayColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

@Composable
private fun OverlayKickerText(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = stageAccent,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun OverlayTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontFamily = displaySerifFontFamily,
        color = onStage,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun OverlayBodyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = onStageMuted,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun OverlayButtonsRow(
    primaryText: String,
    onPrimaryClick: () -> Unit,
    secondaryText: String?,
    onSecondaryClick: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = onPrimaryClick) { Text(text = primaryText) }
        secondaryText?.let { text ->
            OutlinedButton(
                onClick = onSecondaryClick,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = onStage),
            ) {
                Text(text = text)
            }
        }
    }
}
