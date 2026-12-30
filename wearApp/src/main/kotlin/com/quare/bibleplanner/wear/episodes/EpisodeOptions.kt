package com.quare.bibleplanner.wear.episodes

import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.buttonOption
import com.quare.bibleplanner.wear.component.getSleepTimerLabel
import com.quare.bibleplanner.wear.component.switchOption
import com.quare.bibleplanner.wear.component.toSpeedLabel

/*
 * Why: a large screen has the next episode under its controls, so there it isn't offered twice. onLeave closes the options
 * for what is shown elsewhere: the next episode in the player and the passage over it.
 */
internal fun TransformingLazyColumnScope.episodeOptions(
    state: WatchEpisodePlayerUiState.Player,
    isNextOffered: Boolean,
    transformationSpec: TransformationSpec,
    onEvent: (WatchEpisodePlayerUiEvent) -> Unit,
    onLeave: () -> Unit,
) {
    state.nextEpisode?.takeIf { isNextOffered }?.let { episode ->
        buttonOption(
            text = { stringResource(R.string.wear_player_next) },
            transformationSpec = transformationSpec,
            value = { episode.title },
            onClick = {
                onLeave()
                onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
            },
        )
    }
    buttonOption(
        text = { stringResource(R.string.wear_listening_speed) },
        transformationSpec = transformationSpec,
        value = { state.speed.toSpeedLabel() },
        onClick = { onEvent(WatchEpisodePlayerUiEvent.OnSpeedClick) },
    )
    buttonOption(
        text = { stringResource(R.string.wear_listening_sleep_timer) },
        transformationSpec = transformationSpec,
        value = {
            getSleepTimerLabel(
                option = state.sleepTimer,
                endLabel = stringResource(R.string.wear_episode_timer_end),
            )
        },
        onClick = { onEvent(WatchEpisodePlayerUiEvent.OnSleepTimerClick) },
    )
    switchOption(
        text = { stringResource(R.string.wear_episode_show_caption) },
        transformationSpec = transformationSpec,
        isChecked = state.isCaptionShown,
        onToggle = { isEnabled -> onEvent(WatchEpisodePlayerUiEvent.OnCaptionToggle(isEnabled)) },
    )
    buttonOption(
        text = {
            stringResource(
                if (state.isCompleted) {
                    R.string.wear_episode_mark_not_completed
                } else {
                    R.string.wear_episode_mark_completed
                },
            )
        },
        transformationSpec = transformationSpec,
        value = null,
        onClick = { onEvent(WatchEpisodePlayerUiEvent.OnCompletedToggle) },
    )
    state.chapterNumber?.let { chapterNumber ->
        buttonOption(
            text = {
                stringResource(
                    R.string.wear_episode_read_chapter,
                    state.bookId.getBookName(),
                    chapterNumber,
                )
            },
            transformationSpec = transformationSpec,
            value = null,
            onClick = {
                onLeave()
                onEvent(WatchEpisodePlayerUiEvent.OnReadChapterClick)
            },
        )
    }
    item { SecondaryText(text = stringResource(R.string.wear_listening_ai_voices)) }
}
