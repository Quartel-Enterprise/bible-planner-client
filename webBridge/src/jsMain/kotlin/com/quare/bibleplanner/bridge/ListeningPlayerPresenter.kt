@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the JS analogue of NativeViewModels.createListeningPlayer(): the player sheet over the chapter that plays. Its
 * ViewModel pops the sheet itself once listening stops, and on its dismiss.
 */
class ListeningPlayerPresenter {
    private val holder = ViewModelHolder(ChapterListeningPlayerViewModel::class) {
        KoinPlatform.getKoin().get()
    }

    fun observeState(onChange: (JsListeningPlayerState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handlePlayPauseClick() {
        send(ChapterListeningPlayerUiEvent.OnPlayPauseClick)
    }

    fun handlePreviousVerseClick() {
        send(ChapterListeningPlayerUiEvent.OnPreviousVerseClick)
    }

    fun handleNextVerseClick() {
        send(ChapterListeningPlayerUiEvent.OnNextVerseClick)
    }

    fun handlePreviousChapterClick() {
        send(ChapterListeningPlayerUiEvent.OnPreviousChapterClick)
    }

    fun handleNextChapterClick() {
        send(ChapterListeningPlayerUiEvent.OnNextChapterClick)
    }

    // Why: a fraction of the chapter, from 0 to 1, as the position slider gives it.
    fun handleSeek(fraction: Double) {
        send(ChapterListeningPlayerUiEvent.OnSeek(fraction.toFloat().coerceIn(0f, 1f)))
    }

    // Why: seconds as JsListeningSkipKey gives them, back when negative; isRepeat is a held key's.
    fun handleSkipBy(
        seconds: Int,
        isRepeat: Boolean,
    ) {
        send(
            ChapterListeningPlayerUiEvent.OnSkipBy(
                seconds = seconds,
                isRepeat = isRepeat,
            ),
        )
    }

    fun handleSpeedClick(speed: Double) {
        send(ChapterListeningPlayerUiEvent.OnSpeedClick(speed.toFloat()))
    }

    // Why: option is a ListeningSleepTimerOption's key; one this app doesn't know (a newer web build) is ignored.
    fun handleSleepTimerClick(option: String) {
        val selected = option.toSleepTimerOptionOrNull() ?: return
        send(ChapterListeningPlayerUiEvent.OnSleepTimerClick(selected))
    }

    fun handleAutoNextToggle(isEnabled: Boolean) {
        send(ChapterListeningPlayerUiEvent.OnAutoNextToggle(isEnabled))
    }

    fun handleWordHighlightToggle(isEnabled: Boolean) {
        send(ChapterListeningPlayerUiEvent.OnWordHighlightToggle(isEnabled))
    }

    fun handleUnavailableActionClick() {
        send(ChapterListeningPlayerUiEvent.OnUnavailableActionClick)
    }

    fun handleUnlockClick() {
        send(ChapterListeningPlayerUiEvent.OnUnlockClick)
    }

    fun handleDismiss() {
        send(ChapterListeningPlayerUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ChapterListeningPlayerUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
