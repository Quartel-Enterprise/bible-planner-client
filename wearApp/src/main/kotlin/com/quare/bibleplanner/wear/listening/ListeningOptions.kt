package com.quare.bibleplanner.wear.listening

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.IconCompactButton
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.buttonOption
import com.quare.bibleplanner.wear.component.getSleepTimerLabel
import com.quare.bibleplanner.wear.component.switchOption
import com.quare.bibleplanner.wear.component.toSpeedLabel

/*
 * Why: a large screen has the next chapter under its controls, so there it isn't offered twice. onLeave closes the options
 * for it, since the player is what shows it.
 */
internal fun TransformingLazyColumnScope.listeningOptions(
    state: WatchListeningUiState.Player,
    isNextOffered: Boolean,
    transformationSpec: TransformationSpec,
    onEvent: (WatchListeningUiEvent) -> Unit,
    onLeave: () -> Unit,
) {
    state.nextTitle?.takeIf { isNextOffered }?.let { title ->
        buttonOption(
            text = { stringResource(R.string.wear_player_next) },
            transformationSpec = transformationSpec,
            value = { title },
            onClick = {
                onLeave()
                onEvent(WatchListeningUiEvent.OnNextChapterClick)
            },
        )
    }
    buttonOption(
        text = { stringResource(R.string.wear_listening_speed) },
        transformationSpec = transformationSpec,
        value = { state.settings.speed.toSpeedLabel() },
        onClick = { onEvent(WatchListeningUiEvent.OnSpeedClick) },
    )
    buttonOption(
        text = { stringResource(R.string.wear_listening_sleep_timer) },
        transformationSpec = transformationSpec,
        value = {
            getSleepTimerLabel(
                option = state.sleepTimer,
                endLabel = stringResource(R.string.wear_listening_timer_end_of_chapter),
            )
        },
        onClick = { onEvent(WatchListeningUiEvent.OnSleepTimerClick) },
    )
    switchOption(
        text = { stringResource(R.string.wear_listening_auto_next) },
        transformationSpec = transformationSpec,
        isChecked = state.settings.isAutoNextEnabled,
        onToggle = { isEnabled -> onEvent(WatchListeningUiEvent.OnAutoNextToggle(isEnabled)) },
    )
    switchOption(
        text = { stringResource(R.string.wear_listening_word_highlight) },
        transformationSpec = transformationSpec,
        isChecked = state.settings.isWordHighlightEnabled,
        onToggle = { isEnabled -> onEvent(WatchListeningUiEvent.OnWordHighlightToggle(isEnabled)) },
    )
    item { SecondaryText(text = stringResource(R.string.wear_listening_ai_voices)) }
    item {
        IconCompactButton(
            icon = Icons.Default.Stop,
            text = stringResource(R.string.wear_listening_stop),
            onClick = { onEvent(WatchListeningUiEvent.OnStopClick) },
        )
    }
}
