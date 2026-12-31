@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.BookEpisodesSectionViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed BookEpisodesSectionUiState, so status is "hidden" (episodes can't play, or the
 * book has no published series), "loading" or "loaded", and the rest is only filled while it is "loaded".
 */
class JsBookEpisodesSectionState internal constructor(
    val status: String,
    val bookId: String?,
    val coverUrl: String?,
    val areCoverAnimationsEnabled: Boolean,
    val episodeCount: Int,
    val listenedCount: Int,
    val percent: Int,
    val isCompleted: Boolean,
    val continueAction: JsSeriesContinue?,
    val isContinueLoading: Boolean,
)

/*
 * Why: the card of the book's series on its page, with a ViewModel of its own beside the book's, as on the other UIs.
 * The route is the book's; the ViewModel opens the series and plays through the shared back stack and player.
 */
class BookEpisodesSectionPresenter(
    route: JsBookDetailsRoute,
) {
    private val holder = ViewModelHolder(BookEpisodesSectionViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeState(onChange: (JsBookEpisodesSectionState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: an episode started from the card that couldn't play, once, which the web says in the app's snackbar.
    fun observePlaybackFailure(onFailure: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                BookEpisodesSectionUiAction.ShowPlaybackFailure -> onFailure()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleCardClick() {
        send(BookEpisodesSectionUiEvent.OnCardClick)
    }

    fun handleContinueClick() {
        send(BookEpisodesSectionUiEvent.OnContinueClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BookEpisodesSectionUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
