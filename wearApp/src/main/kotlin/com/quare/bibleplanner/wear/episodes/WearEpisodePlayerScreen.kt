package com.quare.bibleplanner.wear.episodes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconMessageItem
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.NoOutputScreen
import com.quare.bibleplanner.wear.component.ProgressScreen
import com.quare.bibleplanner.wear.component.SecondaryText

@Composable
internal fun WearEpisodePlayerScreen(
    uiState: WatchEpisodePlayerUiState,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    when (uiState) {
        WatchEpisodePlayerUiState.Loading -> LoadingScreen()

        is WatchEpisodePlayerUiState.NoOutput -> NoOutputScreen(
            isSpeakerOffered = uiState.isSpeakerOffered,
            onConnectHeadphonesClick = { onEvent(WatchEpisodePlayerUiEvent.OnConnectHeadphonesClick) },
            onUseSpeakerClick = { onEvent(WatchEpisodePlayerUiEvent.OnUseSpeakerClick) },
        )

        is WatchEpisodePlayerUiState.Preparing -> ProgressScreen(
            title = stringResource(R.string.wear_episode_preparing),
            message = uiState.title,
        )

        is WatchEpisodePlayerUiState.Player -> PlayingEpisodeScreen(
            state = uiState,
            onEvent = onEvent,
        )

        is WatchEpisodePlayerUiState.Finished -> FinishedEpisodeScreen(
            state = uiState,
            onEvent = onEvent,
        )

        WatchEpisodePlayerUiState.Locked -> LockedEpisodeScreen(onEvent)

        is WatchEpisodePlayerUiState.Unavailable -> EpisodesUnavailableScreen(
            reason = uiState.reason,
            noConnectionMessage = stringResource(R.string.wear_episode_no_connection_message),
            unavailableTitle = stringResource(R.string.wear_episode_unavailable_title),
            isCrownScrollEnabled = true,
            topItem = null,
            onRetryClick = { onEvent(WatchEpisodePlayerUiEvent.OnRetryClick) },
        )
    }
}

@Composable
private fun FinishedEpisodeScreen(
    state: WatchEpisodePlayerUiState.Finished,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
) {
    val nextEpisode = state.nextEpisode
    val countdownSeconds = state.countdownSeconds
    EdgeButtonScreen(
        buttonText = stringResource(
            if (nextEpisode == null) R.string.wear_listening_dismiss else R.string.wear_episode_listen_now,
        ),
        buttonColors = if (nextEpisode == null) {
            ButtonDefaults.filledTonalButtonColors()
        } else {
            ButtonDefaults.buttonColors()
        },
        isCrownScrollEnabled = true,
        onButtonClick = {
            onEvent(
                if (nextEpisode == null) {
                    WatchEpisodePlayerUiEvent.OnDismissClick
                } else {
                    WatchEpisodePlayerUiEvent.OnNextClick
                },
            )
        },
    ) {
        item {
            IconMessageItem(
                icon = Icons.Default.CheckCircle,
                title = stringResource(R.string.wear_episode_finished),
                message = nextEpisode?.let { episode -> stringResource(R.string.wear_episode_next, episode.title) }
                    ?: stringResource(R.string.wear_episode_last),
            )
        }
        if (nextEpisode != null) {
            item {
                SecondaryText(
                    text = if (countdownSeconds == null) {
                        stringResource(R.string.wear_episode_number, nextEpisode.number)
                    } else {
                        stringResource(R.string.wear_episode_countdown, nextEpisode.number, countdownSeconds)
                    },
                )
            }
            item {
                CompactButton(
                    onClick = {
                        onEvent(
                            if (countdownSeconds == null) {
                                WatchEpisodePlayerUiEvent.OnDismissClick
                            } else {
                                WatchEpisodePlayerUiEvent.OnCountdownCancelClick
                            },
                        )
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(
                        text = stringResource(
                            if (countdownSeconds == null) {
                                R.string.wear_listening_dismiss
                            } else {
                                R.string.wear_episode_cancel
                            },
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedEpisodeScreen(onEvent: (WatchEpisodePlayerUiEvent) -> Unit) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_open_on_phone),
        buttonColors = ButtonDefaults.filledTonalButtonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = { onEvent(WatchEpisodePlayerUiEvent.OnOpenOnPhoneClick) },
    ) {
        item {
            IconMessageItem(
                icon = Icons.Default.Lock,
                title = stringResource(R.string.wear_episode_locked),
                message = stringResource(R.string.wear_episode_locked_message),
            )
        }
    }
}
