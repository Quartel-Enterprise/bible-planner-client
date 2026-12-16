@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodesViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed EpisodesUiState, a BookId or a Kotlin List, so the tab crosses as plain values:
 * status is "loading", "failed", "app_check_failed" (App Check refused the app) or "loaded", and the other fields are
 * only filled while it is "loaded".
 * continueListening is null while searching, and hasFailedSeries asks for a row to try again the series that didn't
 * load.
 */
class JsEpisodesState internal constructor(
    val status: String,
    val searchQuery: String,
    val continueListening: JsEpisodesContinue?,
    val groups: Array<JsEpisodeBookGroup>,
    val isSearchEmpty: Boolean,
    val hasFailedSeries: Boolean,
)

/*
 * Why: the episode the Continue card plays. bookId is the BookId name ("GEN"), bookName and title are already
 * localized, and kind is "continue", "start" or "listen_again", which words the card.
 */
class JsEpisodesContinue internal constructor(
    val bookId: String,
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
    val thumbnailUrl: String?,
    val progressPercent: Int,
    val kind: String,
    val isLocked: Boolean,
    val isFinished: Boolean,
)

// Why: key is the BookGroup key ("pentateuch"), whose title loadBookTitles() gives, as on the Books tab.
class JsEpisodeBookGroup internal constructor(
    val key: String,
    val books: Array<JsEpisodeBook>,
)

// Why: a book's series: bookId is the BookId name, name is already localized, and percent the whole share listened.
class JsEpisodeBook internal constructor(
    val bookId: String,
    val name: String,
    val coverUrl: String?,
    val listenedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isCompleted: Boolean,
    val isComingSoon: Boolean,
)

/*
 * Why: the JS analogue of the Episodes tab's koinViewModel: React reaches EpisodesViewModel through this presenter,
 * which maps its state to exported types and clears its ViewModelHolder on dispose(). Opening a series, the paywall or
 * the login warning navigates through the shared back stack, which NavigationPresenter draws.
 */
class EpisodesPresenter {
    private val holder = ViewModelHolder(EpisodesViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsEpisodesState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: an episode started from the tab that couldn't play, once, which the web says in the app's snackbar.
    fun observePlaybackFailure(onFailure: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                EpisodesUiAction.ShowPlaybackFailure -> onFailure()
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleSearchQueryChange(query: String) {
        send(EpisodesUiEvent.OnSearchQueryChange(query))
    }

    fun handleSearchClear() {
        send(EpisodesUiEvent.OnSearchClear)
    }

    /*
     * Why: openBookId is the series open beside the list, which the ViewModel closes before it opens another one. An
     * unknown id is ignored rather than guessed, so a typo in TypeScript opens nothing.
     */
    fun handleBookClick(
        bookId: String,
        openBookId: String?,
    ) {
        val id = bookId.toBookIdOrNull() ?: return
        send(
            EpisodesUiEvent.OnBookClick(
                bookId = id,
                openBookId = openBookId?.toBookIdOrNull(),
            ),
        )
    }

    fun handleContinueClick() {
        send(EpisodesUiEvent.OnContinueClick)
    }

    fun handleRetryClick() {
        send(EpisodesUiEvent.OnRetryClick)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: EpisodesUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
