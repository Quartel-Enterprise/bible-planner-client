@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.read.presentation.listening.ReadListeningViewModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningEntrySource
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the JS analogue of NativeViewModels.createReadListening(route): the reader's listening (its listen buttons, its
 * mini player, the verse and word being read, the finish offer) beside ReadPresenter, as on the other UIs. The web never
 * has a panel beside the reader, so a tap on the mini player opens the player sheet through the back stack.
 */
class ReadListeningPresenter(
    route: JsReadRoute,
) {
    private val holder = ViewModelHolder(ReadListeningViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeState(onChange: (JsReadListeningState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: the reader on top tells it; one under another screen leaves the notice to that screen.
    fun observeSleepTimerEnded(onEnded: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action == ReadListeningUiAction.ShowSleepTimerEnded) onEnded()
        }
        return JsWatch(watch::cancel)
    }

    // Why: isFromBottomBar tells the phone's bar from the row over the text; a book this app doesn't know is ignored.
    fun handleListenClick(
        bookId: String,
        chapterNumber: Int,
        isFromBottomBar: Boolean,
    ) {
        val book = BookId.entries.firstOrNull { it.name == bookId } ?: return
        send(
            ReadListeningUiEvent.OnListenClick(
                chapter = ChapterLocationModel(
                    bookId = book,
                    chapterNumber = chapterNumber,
                ),
                source = if (isFromBottomBar) ListeningEntrySource.BOTTOM_BAR else ListeningEntrySource.HEADER,
            ),
        )
    }

    // Why: the mini player's controls, by the keys toMiniPlayerEvent reads.
    fun handleMiniPlayerEvent(key: String) {
        toMiniPlayerEvent(key)?.let(::send)
    }

    // Why: the chip brings the verse back itself; the ViewModel only hears of it.
    fun handleBackToVerseClick() {
        send(ReadListeningUiEvent.OnBackToVerseClick)
    }

    fun handleFinishOfferDismissClick() {
        send(ReadListeningUiEvent.OnFinishOfferDismissClick)
    }

    // Why: whether the reader is the screen on top, so the root's mini player steps aside for the reader's own.
    fun handleShownChange(isShown: Boolean) {
        send(ReadListeningUiEvent.OnShownChange(isShown))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ReadListeningUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
