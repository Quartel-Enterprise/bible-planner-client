@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodesViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed EpisodesUiState, a BookId or a Kotlin List, so the tab crosses as plain values:
 * status is "loading", "failed", "app_check_failed" (App Check refused the app) or "loaded", and the other fields are
 * only filled while it is "loaded". failureCause is the connection's problem behind a
 * failure ("server", "offline", "unconfirmed", "slow_network"), null when it was something else.
 * continueListening is null while searching, and hasFailedSeries asks for a row to try again the series that didn't
 * load. searchEpisodes, searchNotice and searchCorrection are the Books tab's reference, notice and typo correction,
 * and voiceSearch, voiceTranscript and microphonePicker its voice search sheet, with the same values.
 */
class JsEpisodesState internal constructor(
    val status: String,
    val failureCause: String?,
    val searchQuery: String,
    val continueListening: JsEpisodesContinue?,
    val groups: Array<JsEpisodeBookGroup>,
    val searchEpisodes: Array<JsEpisodeSearchEpisode>,
    val searchNotice: JsBookReferenceNotice?,
    val searchCorrection: JsSearchCorrection?,
    val isSearchEmpty: Boolean,
    val isFilterEmpty: Boolean,
    val sortOrder: String?,
    val sortedBooks: Array<JsEpisodeBook>,
    val filters: Array<JsFilterOption>,
    val hasFailedSeries: Boolean,
    val areCoverAnimationsEnabled: Boolean,
    val voiceSearch: String,
    val voiceTranscript: String,
    val microphonePicker: JsMicrophonePicker?,
)

// Why: an episode a Bible reference points at ("genesis 3"); bookId is the BookId name and bookName is localized.
class JsEpisodeSearchEpisode internal constructor(
    val bookId: String,
    val bookName: String,
    val row: JsEpisodeRow,
)

/*
 * Why: the episode the Continue card plays. bookId is the BookId name ("GEN"), bookName and title are already
 * localized, and kind is "continue", "start" or "listen_again", which words the card. reason, which titles it, is
 * "continue", "start", "reading_plan", "up_next" or "listen_again".
 */
class JsEpisodesContinue internal constructor(
    val bookId: String,
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
    val thumbnailUrl: String?,
    val progressPercent: Int,
    val durationMinutes: Int,
    val kind: String,
    val reason: String,
    val isTabIntroduced: Boolean,
    val isFree: Boolean,
    val isLocked: Boolean,
    val isFinished: Boolean,
    val proContinuation: JsEpisodesProContinuation?,
)

// Why: the Pro episode the series heard last goes on with, listed under the one the person can play.
class JsEpisodesProContinuation internal constructor(
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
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
    // Why: "free_introduction", "pro" or "included" until something of the series is heard, then null.
    val unstartedAccess: String?,
)

/*
 * Why: the JS analogue of the Episodes tab's koinViewModel: React reaches EpisodesViewModel through this presenter,
 * which maps its state to exported types and clears its ViewModelHolder on dispose(). Opening a series or the paywall
 * navigates through the shared back stack, which NavigationPresenter draws.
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

                is EpisodesUiAction.StartVoiceRecognition,
                EpisodesUiAction.StopVoiceRecognition,
                EpisodesUiAction.OpenMicrophoneSettings,
                -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    /*
     * Why: the browser's speech recognition runs in TypeScript, which starts and stops it when the ViewModel asks. A
     * blocked microphone has no settings page the web can open, so that action is left out.
     */
    fun observeVoiceRecognition(
        onStart: (languageTag: String, microphoneId: String?) -> Unit,
        onStop: () -> Unit,
    ): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is EpisodesUiAction.StartVoiceRecognition -> onStart(action.languageTag, action.microphoneId)
                EpisodesUiAction.StopVoiceRecognition -> onStop()
                EpisodesUiAction.ShowPlaybackFailure, EpisodesUiAction.OpenMicrophoneSettings -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleVoiceSearchClick() {
        send(EpisodesUiEvent.OnVoiceSearchClick)
    }

    fun handleVoiceSearchRetry() {
        send(EpisodesUiEvent.OnVoiceSearchRetry)
    }

    fun handleVoiceSearchTranscript(transcript: String) {
        send(EpisodesUiEvent.OnVoiceSearchTranscript(transcript))
    }

    fun handleVoiceSearchResult(transcript: String) {
        send(EpisodesUiEvent.OnVoiceSearchResult(transcript))
    }

    fun handleVoiceSearchFailure(failure: String) {
        val type = toVoiceSearchFailureOrNull(failure) ?: return
        send(EpisodesUiEvent.OnVoiceSearchFailure(type))
    }

    fun handleVoiceSearchCancel() {
        send(EpisodesUiEvent.OnVoiceSearchCancel)
    }

    fun handleMicrophonesAvailable(
        ids: Array<String>,
        names: Array<String>,
        defaultId: String?,
    ) {
        send(
            EpisodesUiEvent.OnMicrophonesAvailable(
                microphones = toBookMicrophones(
                    ids = ids,
                    names = names,
                ),
                defaultMicrophoneId = defaultId,
            ),
        )
    }

    fun handlePickedMicrophoneUnavailable() {
        send(EpisodesUiEvent.OnPickedMicrophoneUnavailable)
    }

    fun handleMicrophoneSelect(microphoneId: String) {
        send(EpisodesUiEvent.OnMicrophoneSelect(microphoneId))
    }

    fun handleMicrophoneMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) EpisodesUiEvent.OnMicrophoneMenuOpen else EpisodesUiEvent.OnMicrophoneMenuDismiss)
    }

    fun handleMicrophoneDeniedDismiss() {
        send(EpisodesUiEvent.OnMicrophoneDeniedDismiss)
    }

    // Why: a second pick of the selected order clears it, back to the Bible's order, as the ViewModel decides.
    fun handleSortOrderSelect(sortOrder: String) {
        val order = NameSortOrder.entries.find { it.toJsKey() == sortOrder } ?: return
        send(EpisodesUiEvent.OnSortOrderSelect(order))
    }

    // Why: the analytics of the sort and filter menus, as Android reports its dropdowns opening and closing.
    fun handleSortMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) EpisodesUiEvent.OnToggleSortMenu else EpisodesUiEvent.OnDismissSortMenu)
    }

    // Why: an unknown key is ignored rather than guessed, so a typo in TypeScript changes nothing.
    fun handleFilterToggle(filter: String) {
        val type = EpisodeFilterType.entries.find { it.toJsKey() == filter } ?: return
        send(EpisodesUiEvent.OnToggleFilter(type))
    }

    fun handleFilterMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) EpisodesUiEvent.OnToggleFilterMenu else EpisodesUiEvent.OnDismissFilterMenu)
    }

    fun handleSearchQueryChange(query: String) {
        send(EpisodesUiEvent.OnSearchQueryChange(query))
    }

    // Why: a suggestion no longer on screen (the search changed meanwhile) is ignored, and false tells the field so.
    fun handleSearchSuggestionClick(bookId: String): Boolean {
        val state = holder.viewModel.uiState.value as? EpisodesUiState.Loaded ?: return false
        val suggestion = state.searchCorrection?.suggestions?.find { it.id.name == bookId } ?: return false
        send(EpisodesUiEvent.OnSearchSuggestionClick(suggestion))
        return true
    }

    // Why: plays an episode a reference points at; an unknown book id is ignored rather than guessed.
    fun handleSearchEpisodeClick(
        bookId: String,
        episodeNumber: Int,
    ) {
        val id = bookId.toBookIdOrNull() ?: return
        send(
            EpisodesUiEvent.OnSearchEpisodeClick(
                bookId = id,
                episodeNumber = episodeNumber,
            ),
        )
    }

    // Why: the Enter key plays the first episode a reference points at, if any.
    fun handleSearchSubmit() {
        send(EpisodesUiEvent.OnSearchSubmit)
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

    fun handleProContinuationClick() {
        send(EpisodesUiEvent.OnProContinuationClick)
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
