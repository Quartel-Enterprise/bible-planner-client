@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.viewmodel.BookFinaleViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: bookId is the BookId name ("RUT"); the presenter takes this object back, so TypeScript never builds a route.
class JsBookFinaleRoute internal constructor(
    internal val route: BookFinaleNavRoute,
) {
    val bookId: String get() = route.bookId
}

/*
 * Why: TypeScript can't use the sealed state or a Kotlin List, so the sheet crosses as plain values: initialReadShare,
 * from 0 to 1, is where the color rises from, and coverPassages has no book name ("3:15–17").
 */
class JsBookFinaleState internal constructor(
    val bookId: String,
    val cover: JsBookCover,
    val initialReadShare: Double,
    val isFinalePlaying: Boolean,
    val areCoverAnimationsEnabled: Boolean,
    val coverPassages: Array<String>,
)

/*
 * Why: the sheet of a book just finished, a dialog route. React reaches its ViewModel through this presenter, which maps
 * its state to exported types and clears its ViewModelHolder on dispose(): that is also what marks as seen a finale
 * closed in the middle, so dispose() must follow the sheet's close.
 */
class BookFinalePresenter(
    route: JsBookFinaleRoute,
) {
    private val holder = ViewModelHolder(BookFinaleViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    // Why: null while the book loads.
    fun observeState(onChange: (JsBookFinaleState?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleFinaleEnd() {
        send(BookFinaleUiEvent.OnFinaleEnd)
    }

    // Why: the cover couldn't be drawn, so the finale stays unseen for the next visit.
    fun handleCoverFail() {
        send(BookFinaleUiEvent.OnCoverFail)
    }

    // Why: plays the finale again, and does nothing before it was seen.
    fun handleCoverClick() {
        send(BookFinaleUiEvent.OnCoverClick)
    }

    fun handleContinue() {
        send(BookFinaleUiEvent.OnContinueClick)
    }

    fun handleDismiss() {
        send(BookFinaleUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BookFinaleUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
