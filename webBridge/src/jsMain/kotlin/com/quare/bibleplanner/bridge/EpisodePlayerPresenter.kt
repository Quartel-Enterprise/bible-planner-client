@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePictureInPictureControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the JS analogue of NativeViewModels.createEpisodePlayer(): the episode player screen. React reaches its
 * ViewModel through this presenter, which maps its state to exported types and clears its ViewModelHolder on dispose().
 * The ViewModel navigates through the shared back stack itself (closing, the paywall of a locked next episode, a
 * reference opening the reader). The keys React sends (sheet, shortcut, language, sleep timer) map back to their enums,
 * and one this app doesn't know (a newer web build) is ignored.
 */
class EpisodePlayerPresenter(
    private val route: JsEpisodePlayerRoute,
) {
    private val holder = ViewModelHolder(EpisodePlayerViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    private val transcriptCache = TranscriptJsCache()

    private val partsCache = TimelinePartsJsCache()

    private val rowsCache = EpisodeRowsJsCache()

    private val shortcutsCache = ShortcutsJsCache()

    fun observeState(onChange: (JsEpisodePlayerState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            onChange(
                state.toJs(
                    transcriptCache = transcriptCache,
                    partsCache = partsCache,
                    rowsCache = rowsCache,
                    shortcutsCache = shortcutsCache,
                ),
            )
        }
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

    /*
     * Why: a key of the player was pressed: shortcut is the EpisodePlayerShortcut's key, and isRepeat a held key's. The
     * full screen, the mini player and the volume are the page's, which does them and reports the key here.
     */
    fun handleShortcutPress(
        shortcut: String,
        isRepeat: Boolean,
    ) {
        send(
            EpisodePlayerUiEvent.OnShortcutPress(
                shortcut = shortcut.toEpisodePlayerShortcutOrNull() ?: return,
                isRepeat = isRepeat,
            ),
        )
    }

    fun handleShortcutPercentPress(percent: Int) {
        send(EpisodePlayerUiEvent.OnShortcutPercentPress(percent))
    }

    // Why: a key of the shortcuts' list was clicked to change it; key is null for an empty slot.
    fun handleShortcutKeyClick(
        shortcut: String,
        key: String?,
    ) {
        send(
            EpisodePlayerShortcutEditUiEvent.OnKeyClick(
                shortcut = shortcut.toEpisodePlayerShortcutOrNull() ?: return,
                key = key,
            ),
        )
    }

    // Why: the key pressed for the one being changed; null for one the player can't use.
    fun handleShortcutNewKeyPress(key: String?) {
        send(EpisodePlayerShortcutEditUiEvent.OnNewKeyPress(key))
    }

    fun handleShortcutReplaceClick() {
        send(EpisodePlayerShortcutEditUiEvent.OnReplaceClick)
    }

    fun handleShortcutEditCancelClick() {
        send(EpisodePlayerShortcutEditUiEvent.OnCancelClick)
    }

    fun handleShortcutsRestoreClick() {
        send(EpisodePlayerShortcutEditUiEvent.OnRestoreDefaultsClick)
    }

    fun handleTranscriptLineClick(lineNumber: Int) {
        send(EpisodePlayerUiEvent.OnTranscriptLineClick(lineNumber))
    }

    fun handleTimelinePartClick(lineNumber: Int) {
        send(EpisodePlayerUiEvent.OnTimelinePartClick(lineNumber))
    }

    fun handleTimelinePartsToggle(isExpanded: Boolean) {
        send(EpisodePlayerUiEvent.OnTimelinePartsToggle(isExpanded))
    }

    fun handleRetryClick() {
        send(EpisodePlayerUiEvent.OnRetryClick)
    }

    fun handleReplayClick() {
        send(EpisodePlayerUiEvent.OnReplayClick)
    }

    fun handleAudioOnlyToggle(isEnabled: Boolean) {
        send(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled))
    }

    fun handleTranscriptOpen() {
        send(EpisodePlayerUiEvent.OnTranscriptOpen)
    }

    fun handleTranscriptClose() {
        send(EpisodePlayerUiEvent.OnTranscriptClose)
    }

    fun handleAutoPlayNextToggle(isEnabled: Boolean) {
        send(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled))
    }

    fun handleVolumeChange(percent: Int) {
        send(EpisodePlayerUiEvent.OnVolumeChange(percent))
    }

    fun handleMuteToggle(isMuted: Boolean) {
        send(EpisodePlayerUiEvent.OnMuteToggle(isMuted))
    }

    fun handleTheaterModeToggle(isEnabled: Boolean) {
        send(EpisodePlayerUiEvent.OnTheaterModeToggle(isEnabled))
    }

    // Why: a row of the series in the player; it plays there, or opens the paywall when locked.
    fun handleEpisodeRowClick(episodeNumber: Int) {
        send(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber))
    }

    // Why: isFinished is what the episode is marked as. The web keeps no downloads, so it sends no download event.
    fun handleFinishedToggle(
        episodeNumber: Int,
        isFinished: Boolean,
    ) {
        send(
            EpisodePlayerUiEvent.OnFinishedToggle(
                episodeNumber = episodeNumber,
                isFinished = isFinished,
            ),
        )
    }

    // Why: vote is "like" or "dislike", as the state's vote names it; tapping the chosen one again clears it.
    fun handleVoteClick(vote: String) {
        val tapped = EpisodeVoteModel.entries.firstOrNull { entry -> entry.name.lowercase() == vote } ?: return
        send(EpisodePlayerUiEvent.OnVoteClick(tapped))
    }

    // Why: method and source are their analytics values ("copy", "share_popover"); the page shares the link itself.
    fun handleLinkShare(
        episodeNumber: Int,
        method: String,
        source: String,
        hasStartTime: Boolean,
    ) {
        send(
            EpisodePlayerUiEvent.OnLinkShare(
                bookId = route.bookId.toBookIdOrNull() ?: return,
                episodeNumber = episodeNumber,
                method = method.toLinkShareMethodOrNull() ?: return,
                source = source.toLinkShareSourceOrNull() ?: return,
                hasStartTime = hasStartTime,
            ),
        )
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

    // Why: source is the EpisodeSpeedChangeSource's key ("preset", "step" or "slider").
    fun handleSpeedChange(
        speed: Double,
        source: String,
    ) {
        val changeSource = EpisodeSpeedChangeSource.entries.firstOrNull { it.key == source } ?: return
        send(
            EpisodePlayerUiEvent.OnSpeedChange(
                speed = speed.toFloat(),
                source = changeSource,
            ),
        )
    }

    fun handleSleepTimerClick(option: String) {
        val selected = option.toSleepTimerOptionOrNull() ?: return
        send(EpisodePlayerUiEvent.OnSleepTimerClick(selected))
    }

    fun handleNextEpisodeClick() {
        send(EpisodePlayerUiEvent.OnNextEpisodeClick)
    }

    fun handlePreviousEpisodeClick() {
        send(EpisodePlayerUiEvent.OnPreviousEpisodeClick)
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

    // Why: whether the stage is seen, in the page or in its window; a hidden tab plays the audio on but draws no stage.
    fun handleVisibleChange(isVisible: Boolean) {
        send(EpisodePlayerUiEvent.OnVisibleChange(isVisible))
    }

    /*
     * Why: only the window opening is sent. Closing it leaves the tab playing, as it plays without the window,
     * since the page can't tell the person closing it from them refusing the browser's permission for it.
     */
    fun handlePictureInPictureEnter() {
        send(
            EpisodePlayerUiEvent.OnPictureInPictureChange(
                isActive = true,
                isDismissed = false,
            ),
        )
    }

    // Why: control is the EpisodePictureInPictureControl in lower case ("play_pause", "skip_forward").
    fun handlePictureInPictureControlClick(control: String) {
        val clicked = EpisodePictureInPictureControl.entries
            .firstOrNull { entry -> entry.name.lowercase() == control } ?: return
        send(EpisodePlayerUiEvent.OnPictureInPictureControlClick(clicked))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: EpisodePlayerUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
