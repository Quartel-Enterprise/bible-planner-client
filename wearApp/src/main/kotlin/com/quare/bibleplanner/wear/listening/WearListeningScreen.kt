package com.quare.bibleplanner.wear.listening

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUnavailableReason
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconMessageItem
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.ProgressScreen

@Composable
internal fun WearListeningScreen(
    uiState: WatchListeningUiState,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    when (uiState) {
        WatchListeningUiState.Loading -> LoadingScreen()

        is WatchListeningUiState.NoOutput -> NoOutputScreen(
            isSpeakerOffered = uiState.isSpeakerOffered,
            onEvent = onEvent,
        )

        is WatchListeningUiState.Preparing -> ProgressScreen(
            title = stringResource(R.string.wear_listening_preparing),
            message = uiState.title,
        )

        is WatchListeningUiState.Player -> WearListeningPlayerScreen(
            state = uiState,
            onEvent = onEvent,
        )

        is WatchListeningUiState.Finished -> FinishedScreen(
            state = uiState,
            onEvent = onEvent,
        )

        is WatchListeningUiState.LimitReached -> LimitReachedScreen(
            isFreeChapterUsed = uiState.isFreeChapterUsed,
            onEvent = onEvent,
        )

        is WatchListeningUiState.Unavailable -> UnavailableScreen(
            state = uiState,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun NoOutputScreen(
    isSpeakerOffered: Boolean,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_listening_connect_headphones),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = { onEvent(WatchListeningUiEvent.OnConnectHeadphonesClick) },
    ) {
        item {
            IconMessageItem(
                icon = Icons.Default.Headphones,
                title = stringResource(R.string.wear_listening_no_output_title),
                message = stringResource(R.string.wear_listening_no_output_message),
            )
        }
        if (isSpeakerOffered) {
            item {
                CompactButton(
                    onClick = { onEvent(WatchListeningUiEvent.OnUseSpeakerClick) },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(text = stringResource(R.string.wear_listening_use_speaker))
                }
            }
        }
    }
}

// Why: a chapter already read has nothing left to ask, so leaving becomes the screen's action.
@Composable
private fun FinishedScreen(
    state: WatchListeningUiState.Finished,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    val dismissText = stringResource(R.string.wear_listening_dismiss)
    EdgeButtonScreen(
        buttonText = if (state.canMarkAsRead) stringResource(R.string.wear_mark_as_read) else dismissText,
        buttonColors = if (state.canMarkAsRead) {
            ButtonDefaults.buttonColors()
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        isCrownScrollEnabled = true,
        onButtonClick = {
            onEvent(
                if (state.canMarkAsRead) {
                    WatchListeningUiEvent.OnMarkAsReadClick
                } else {
                    WatchListeningUiEvent.OnDismissClick
                },
            )
        },
    ) {
        item {
            IconMessageItem(
                icon = Icons.Default.CheckCircle,
                title = stringResource(R.string.wear_listening_finished, state.title),
                message = state.nextTitle?.let { title -> stringResource(R.string.wear_listening_playing_next, title) }
                    ?: stringResource(R.string.wear_listening_whole_chapter_heard),
            )
        }
        if (state.canMarkAsRead) {
            item {
                CompactButton(
                    onClick = { onEvent(WatchListeningUiEvent.OnDismissClick) },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(text = dismissText)
                }
            }
        }
    }
}

@Composable
private fun LimitReachedScreen(
    isFreeChapterUsed: Boolean,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_open_on_phone),
        buttonColors = ButtonDefaults.filledTonalButtonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = { onEvent(WatchListeningUiEvent.OnOpenOnPhoneClick) },
    ) {
        item {
            IconMessageItem(
                icon = Icons.Default.Lock,
                title = stringResource(
                    if (isFreeChapterUsed) R.string.wear_listening_limit_title else R.string.wear_listening_pro_title,
                ),
                message = stringResource(R.string.wear_listening_limit_message),
            )
        }
    }
}

@Composable
private fun UnavailableScreen(
    state: WatchListeningUiState.Unavailable,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_try_again),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = { onEvent(WatchListeningUiEvent.OnRetryClick) },
    ) {
        item {
            when (state.reason) {
                WatchListeningUnavailableReason.NO_CONNECTION -> IconMessageItem(
                    icon = Icons.Default.CloudOff,
                    title = stringResource(R.string.wear_no_connection_title),
                    message = stringResource(R.string.wear_listening_no_connection_message),
                )

                WatchListeningUnavailableReason.VERSION_NOT_NARRATED -> IconMessageItem(
                    icon = Icons.Default.VoiceOverOff,
                    title = stringResource(R.string.wear_listening_version_title, state.versionId),
                    message = stringResource(R.string.wear_listening_version_message),
                )

                WatchListeningUnavailableReason.NARRATION_PAUSED -> IconMessageItem(
                    icon = Icons.Default.VoiceOverOff,
                    title = stringResource(R.string.wear_listening_paused_title),
                    message = stringResource(R.string.wear_listening_paused_message),
                )

                WatchListeningUnavailableReason.AUDIO_UNAVAILABLE -> IconMessageItem(
                    icon = Icons.Default.ErrorOutline,
                    title = stringResource(R.string.wear_listening_unavailable_title),
                    message = stringResource(R.string.wear_listening_unavailable_message),
                )
            }
        }
    }
}
