package com.quare.bibleplanner.wear.listening

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.PlayPauseStyle
import com.quare.bibleplanner.wear.component.PlaybackRowItem
import com.quare.bibleplanner.wear.component.PlayerActionsRow
import com.quare.bibleplanner.wear.component.PlayerOptionsDialog
import com.quare.bibleplanner.wear.component.PlayerScaffold
import com.quare.bibleplanner.wear.component.PlayerSoundDialog
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.isAmbient
import com.quare.bibleplanner.wear.component.isLargeScreen
import com.quare.bibleplanner.wear.component.rememberWearVolume

@Composable
internal fun WearListeningPlayerScreen(
    state: WatchListeningUiState.Player,
    onEvent: (WatchListeningUiEvent) -> Unit,
) {
    val isAmbient = isAmbient()
    val isLargeScreen = isLargeScreen()
    val volume = rememberWearVolume()
    var isSoundShown by rememberSaveable { mutableStateOf(false) }
    var areOptionsShown by rememberSaveable { mutableStateOf(false) }
    PlayerScaffold(
        volume = volume,
        background = {},
        playback = {
            PlaybackRowItem(
                isPlaying = state.isPlaying,
                playPauseStyle = if (isAmbient) {
                    PlayPauseStyle.Outlined
                } else {
                    PlayPauseStyle.WithProgress(state.progress)
                },
                backwardIcon = Icons.Default.SkipPrevious,
                backwardDescription = stringResource(R.string.wear_listening_previous_verse),
                forwardIcon = Icons.Default.SkipNext,
                forwardDescription = stringResource(R.string.wear_listening_next_verse),
                onBackwardClick = { onEvent(WatchListeningUiEvent.OnPreviousVerseClick) },
                onPlayPauseClick = { onEvent(WatchListeningUiEvent.OnPlayPauseClick) },
                onForwardClick = { onEvent(WatchListeningUiEvent.OnNextVerseClick) },
            )
        },
        actions = {
            PlayerActionsRow(
                outputDevice = state.outputDevice,
                isVisible = !isAmbient,
                nextIcon = Icons.Default.FastForward,
                nextDescription = state.nextTitle?.let { title -> stringResource(R.string.wear_episode_next, title) },
                onSoundClick = { isSoundShown = true },
                onNextClick = { onEvent(WatchListeningUiEvent.OnNextChapterClick) },
                onMoreClick = { areOptionsShown = true },
            )
        },
    ) {
        // Why: the always-on screen is redrawn once a minute, so its verse would be an old one.
        if (isAmbient) {
            Text(
                text = state.title,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
        } else {
            VerseText(state)
        }
    }
    PlayerSoundDialog(
        isVisible = isSoundShown,
        volume = volume,
        outputDevice = state.outputDevice,
        onOutputClick = { onEvent(WatchListeningUiEvent.OnOutputClick) },
        onDismiss = { isSoundShown = false },
    )
    PlayerOptionsDialog(
        isVisible = areOptionsShown,
        title = state.title,
        details = listOf(
            pluralStringResource(
                R.plurals.wear_listening_remaining_minutes,
                state.remainingMinutes,
                state.remainingMinutes,
            ),
        ),
        onDismiss = { areOptionsShown = false },
    ) { transformationSpec ->
        listeningOptions(
            state = state,
            isNextOffered = !isLargeScreen,
            transformationSpec = transformationSpec,
            onEvent = onEvent,
            onLeave = { areOptionsShown = false },
        )
    }
}

@Composable
private fun VerseText(state: WatchListeningUiState.Player) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SecondaryText(
            text = stringResource(
                R.string.wear_listening_position,
                state.title,
                state.verseNumber,
                state.lastVerseNumber,
            ),
            maxLines = 1,
        )
        ReadVerseText(
            text = state.verseText,
            readRange = state.readRange,
            isWordHighlighted = state.settings.isWordHighlightEnabled,
            modifier = Modifier.weight(
                weight = 1f,
                fill = false,
            ),
        )
    }
}
