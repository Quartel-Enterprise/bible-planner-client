package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import com.quare.bibleplanner.feature.episodes.presentation.model.canSkip
import kotlin.time.Duration
import kotlin.time.DurationUnit

/*
 * Why: a key does what its button does, by sending that button's event, so its progress, paywall and analytics rules
 * hold. The full screen, the mini player, and the player's own volume are the platform's, which does them itself and
 * reports the key here only to be counted.
 */
internal class EpisodePlayerShortcutActions(
    private val trackEvent: TrackEvent,
) {
    private val usedShortcuts = mutableSetOf<EpisodePlayerShortcut>()

    fun onShortcutPress(
        shortcut: EpisodePlayerShortcut,
        isRepeat: Boolean,
        state: EpisodePlayerUiState,
        send: (EpisodePlayerUiEvent) -> Unit,
    ) {
        if (state !is EpisodePlayerUiState.Loaded || (isRepeat && !shortcut.isRepeatable)) return
        trackFirstUse(shortcut)
        shortcut
            .toEventOrNull(
                state = state,
                isRepeat = isRepeat,
            )?.let(send)
    }

    fun onPercentPress(
        percent: Int,
        state: EpisodePlayerUiState,
        send: (EpisodePlayerUiEvent) -> Unit,
    ) {
        if (state !is EpisodePlayerUiState.Loaded) return
        trackFirstUse(EpisodePlayerShortcut.SEEK_TO_PERCENT)
        state.toSeekOrNull(state.duration * (percent / PERCENT_TOTAL))?.let(send)
    }

    /*
     * Why: a key is pressed many times over an episode, so each shortcut counts once per player; its button's event
     * still counts every use.
     */
    private fun trackFirstUse(shortcut: EpisodePlayerShortcut) {
        if (!usedShortcuts.add(shortcut)) return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_USED,
            params = mapOf(AnalyticsParams.SHORTCUT to shortcut.key),
        )
    }

    private fun EpisodePlayerShortcut.toEventOrNull(
        state: EpisodePlayerUiState.Loaded,
        isRepeat: Boolean,
    ): EpisodePlayerUiEvent? = when (this) {
        EpisodePlayerShortcut.PLAY_PAUSE -> state.toPlayEventOrNull()

        EpisodePlayerShortcut.SKIP_BACKWARD_SHORT -> state.toSkipOrNull(
            seconds = -SHORT_SKIP_SECONDS,
            isRepeat = isRepeat,
        )

        EpisodePlayerShortcut.SKIP_FORWARD_SHORT -> state.toSkipOrNull(
            seconds = SHORT_SKIP_SECONDS,
            isRepeat = isRepeat,
        )

        EpisodePlayerShortcut.SKIP_BACKWARD -> state.toSkipOrNull(
            seconds = -SKIP_SECONDS,
            isRepeat = isRepeat,
        )

        EpisodePlayerShortcut.SKIP_FORWARD -> state.toSkipOrNull(
            seconds = SKIP_SECONDS,
            isRepeat = isRepeat,
        )

        EpisodePlayerShortcut.SEEK_TO_START -> state.toSeekOrNull(Duration.ZERO)

        EpisodePlayerShortcut.SEEK_TO_END -> state.toSeekOrNull(state.duration)

        EpisodePlayerShortcut.SLOWER -> state.speedControl.slower?.let(::createSpeedStep)

        EpisodePlayerShortcut.FASTER -> state.speedControl.faster?.let(::createSpeedStep)

        EpisodePlayerShortcut.PREVIOUS_EPISODE -> EpisodePlayerUiEvent.OnPreviousEpisodeClick

        EpisodePlayerShortcut.NEXT_EPISODE -> EpisodePlayerUiEvent.OnNextEpisodeClick

        EpisodePlayerShortcut.THEATER_MODE -> EpisodePlayerUiEvent.OnTheaterModeToggle(!state.isTheaterModeEnabled)

        EpisodePlayerShortcut.SUBTITLES -> EpisodePlayerUiEvent.OnSubtitlesToggle(!state.isSubtitlesEnabled)

        EpisodePlayerShortcut.TRANSCRIPT -> state.toTranscriptEvent()

        EpisodePlayerShortcut.SHORTCUTS_LIST -> EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS)

        EpisodePlayerShortcut.SEEK_TO_PERCENT,
        EpisodePlayerShortcut.FULL_SCREEN,
        EpisodePlayerShortcut.MINIMIZE,
        EpisodePlayerShortcut.MUTE,
        EpisodePlayerShortcut.VOLUME_UP,
        EpisodePlayerShortcut.VOLUME_DOWN,
        -> null
    }

    /*
     * Why: a card covers the play button while the episode loads, after a failure and at the end: the last two have a
     * button of their own, which the key presses.
     */
    private fun EpisodePlayerUiState.Loaded.toPlayEventOrNull(): EpisodePlayerUiEvent? = when (status) {
        EpisodePlayerStatus.ENDED -> EpisodePlayerUiEvent.OnReplayClick

        EpisodePlayerStatus.FAILED -> EpisodePlayerUiEvent.OnRetryClick

        EpisodePlayerStatus.LOADING -> EpisodePlayerUiEvent.OnPlayPauseClick.takeIf { frame != null }

        EpisodePlayerStatus.PLAYING,
        EpisodePlayerStatus.PAUSED,
        -> EpisodePlayerUiEvent.OnPlayPauseClick
    }

    private fun EpisodePlayerUiState.Loaded.toTranscriptEvent(): EpisodePlayerUiEvent = if (isTranscriptOpen) {
        EpisodePlayerUiEvent.OnTranscriptClose
    } else {
        EpisodePlayerUiEvent.OnTranscriptOpen
    }

    private fun EpisodePlayerUiState.Loaded.toSkipOrNull(
        seconds: Int,
        isRepeat: Boolean,
    ): EpisodePlayerUiEvent? = if (status.canSkip) {
        EpisodePlayerUiEvent.OnSkipBy(
            seconds = seconds,
            isRepeat = isRepeat,
        )
    } else {
        null
    }

    private fun EpisodePlayerUiState.Loaded.toSeekOrNull(position: Duration): EpisodePlayerUiEvent? =
        if (status.canSkip) EpisodePlayerUiEvent.OnSeek(position.toDouble(DurationUnit.SECONDS)) else null

    private fun createSpeedStep(speed: Float): EpisodePlayerUiEvent = EpisodePlayerUiEvent.OnSpeedChange(
        speed = speed,
        source = EpisodeSpeedChangeSource.STEP,
    )

    private companion object {
        const val SHORT_SKIP_SECONDS = 5
        const val SKIP_SECONDS = 10
        const val PERCENT_TOTAL = 100.0
    }
}
