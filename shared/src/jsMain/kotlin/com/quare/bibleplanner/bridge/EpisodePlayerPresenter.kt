@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the JS analogue of NativeViewModels.createEpisodePlayer(): the episode player screen. React reaches its
 * ViewModel through this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose().
 * The ViewModel navigates through the shared back stack itself (closing, the paywall of a locked next episode, a
 * reference opening the reader). The keys React sends (mode, sheet, language, sleep timer) map back to their enums,
 * and one this app doesn't know (a newer web build) is ignored.
 */
class EpisodePlayerPresenter(
    route: JsEpisodePlayerRoute,
) {
    private val holder = ViewModelHolder(EpisodePlayerViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    private val transcriptCache = TranscriptJsCache()

    fun observeState(onChange: (JsEpisodePlayerState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs(transcriptCache)) }
        return JsWatch(watch::cancel)
    }

    fun handlePlayPauseClick() {
        send(EpisodePlayerUiEvent.OnPlayPauseClick)
    }

    fun handleSkipForwardClick() {
        send(EpisodePlayerUiEvent.OnSkipForwardClick)
    }

    fun handleSkipBackwardClick() {
        send(EpisodePlayerUiEvent.OnSkipBackwardClick)
    }

    fun handleSeek(positionSeconds: Double) {
        send(EpisodePlayerUiEvent.OnSeek(positionSeconds))
    }

    fun handleTranscriptLineClick(lineNumber: Int) {
        send(EpisodePlayerUiEvent.OnTranscriptLineClick(lineNumber))
    }

    fun handleRetryClick() {
        send(EpisodePlayerUiEvent.OnRetryClick)
    }

    fun handleReplayClick() {
        send(EpisodePlayerUiEvent.OnReplayClick)
    }

    fun handleModeClick(mode: String) {
        val selected = mode.toEpisodePlayerModeOrNull() ?: return
        send(EpisodePlayerUiEvent.OnModeClick(selected))
    }

    fun handleSheetOpen(sheet: String) {
        val selected = sheet.toEpisodePlayerSheetOrNull() ?: return
        send(EpisodePlayerUiEvent.OnSheetOpen(selected))
    }

    fun handleSheetDismiss() {
        send(EpisodePlayerUiEvent.OnSheetDismiss)
    }

    fun handleSubtitlesToggle(isEnabled: Boolean) {
        send(EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled))
    }

    fun handleSpeakerNameToggle(isEnabled: Boolean) {
        send(EpisodePlayerUiEvent.OnSpeakerNameToggle(isEnabled))
    }

    // Why: locale is the language's tag ("pt-BR"), as the state's languages give it.
    fun handleLanguageClick(locale: String) {
        val language = locale.toLanguageOrNull() ?: return
        send(EpisodePlayerUiEvent.OnLanguageClick(language))
    }

    fun handleSpeedClick(speed: Double) {
        send(EpisodePlayerUiEvent.OnSpeedClick(speed.toFloat()))
    }

    fun handleSleepTimerClick(option: String) {
        val selected = option.toSleepTimerOptionOrNull() ?: return
        send(EpisodePlayerUiEvent.OnSleepTimerClick(selected))
    }

    fun handleNextEpisodeClick() {
        send(EpisodePlayerUiEvent.OnNextEpisodeClick)
    }

    fun handleCountdownCancelClick() {
        send(EpisodePlayerUiEvent.OnCountdownCancelClick)
    }

    fun handleReferenceClick(reference: String) {
        send(EpisodePlayerUiEvent.OnReferenceClick(reference))
    }

    // Why: sent once the person closes the series' celebration; the next episode's countdown waits for it.
    fun handleSeriesCompletedShown(episodeCount: Int) {
        send(EpisodePlayerUiEvent.OnSeriesCompletedShown(episodeCount))
    }

    fun handleCloseClick() {
        send(EpisodePlayerUiEvent.OnCloseClick)
    }

    // Why: whether the player is the screen on top, so the root's episode mini player steps aside for it.
    fun handleShownChange(isShown: Boolean) {
        send(EpisodePlayerUiEvent.OnShownChange(isShown))
    }

    // Why: whether the page is visible; a hidden tab plays the audio on but draws no stage.
    fun handleVisibleChange(isVisible: Boolean) {
        send(EpisodePlayerUiEvent.OnVisibleChange(isVisible))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: EpisodePlayerUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
