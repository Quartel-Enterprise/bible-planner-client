@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.feature.books.presentation.viewmodel.BooksViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed BooksUiState, a Kotlin List or an enum, so the books cross as plain values:
 * testament is "all", "old" or "new", sortOrder is "alphabetical_ascending", "alphabetical_descending" or null for
 * the canonical order, and layout is "list", "grid", "grid_medium" or "grid_dense" (the largest cards to the smallest).
 * While a search, filter or sort is active,
 * showsTestamentToggle is false and the screen shows filteredBooks as one flat list instead of the groups.
 */
class JsBooksState internal constructor(
    val testament: String,
    val searchQuery: String,
    val highlightQuery: String,
    val searchCorrection: JsSearchCorrection?,
    val passages: Array<JsBookPassage>,
    val referenceNotice: JsBookReferenceNotice?,
    val voiceSearch: String,
    val voiceTranscript: String,
    val microphonePicker: JsMicrophonePicker?,
    val showsTestamentToggle: Boolean,
    val groups: Array<JsBookGroup>,
    val filteredBooks: Array<JsBook>,
    val filters: Array<JsFilterOption>,
    val sortOrder: String?,
    val layout: String,
    val areCoverAnimationsEnabled: Boolean,
)

// Why: null unless there is more than one input to choose from; selectedId is the one voice search listens on.
class JsMicrophonePicker internal constructor(
    val microphones: Array<JsMicrophone>,
    val selectedId: String,
)

// Why: id is the browser's deviceId and name its label.
class JsMicrophone internal constructor(
    val id: String,
    val name: String,
)

/*
 * Why: key is the group ("pentateuch", "gospels", "pauline_epistles"...), whose title loadBookTitles() gives, and
 * testament is "old" or "new".
 */
class JsBookGroup internal constructor(
    val key: String,
    val testament: String,
    val books: Array<JsBook>,
)

/*
 * Why: id is the BookId name ("GEN"), name is already localized by the ViewModel, progress is the read share from 0 to
 * 1, and the two texts are the ones every UI shows ("3 / 50", "6%").
 */
class JsBook internal constructor(
    val id: String,
    val name: String,
    val chapterProgressText: String,
    val progress: Double,
    val percentageText: String,
    val isCompleted: Boolean,
    val isFavorite: Boolean,
    val cover: JsBookCover?,
)

/*
 * Why: null until the finales seen are read, and the book keeps its icon meanwhile. readShare, from 0 to 1, is how
 * much of the cover is colored, and isFinaleVisible is only true once the finale was seen. CoverPresenter has the
 * files.
 */
class JsBookCover internal constructor(
    val readShare: Double,
    val isCheckVisible: Boolean,
    val isFinaleVisible: Boolean,
)

/*
 * Why: set when nothing matched the search as typed: the items shown (books, series, versions) are those of shownName,
 * and each suggestion is another name just as close, which the presenter's handleSearchSuggestionClick puts in the
 * search field.
 */
class JsSearchCorrection internal constructor(
    val shownName: String,
    val typedQuery: String,
    val suggestions: Array<JsSearchSuggestion>,
)

// Why: id is the BookId name ("JOB") or the version id ("NVI"), and name is already localized.
class JsSearchSuggestion internal constructor(
    val id: String,
    val name: String,
)

/*
 * Why: a passage the search text names as a reference ("gn 1:13"), opened with handlePassageClick(title).
 * verseTextState is "chapter" for a whole chapter (the row says which of chapterCount it is), "loading", "unavailable"
 * when no Bible version is downloaded, "hidden" when there is no text to show though a version is downloaded, or "loaded" with verseText.
 */
class JsBookPassage internal constructor(
    val bookId: String,
    val title: String,
    val chapterNumber: Int,
    val chapterCount: Int,
    val isChapterRead: Boolean,
    val verseTextState: String,
    val verseText: String?,
)

/*
 * Why: kind is "chapter" when bookName has no chapter chapterNumber (count is its chapter count, verseNumber is null)
 * and "verse" when chapterNumber has no verse verseNumber (count is its verse count).
 */
class JsBookReferenceNotice internal constructor(
    val kind: String,
    val bookName: String,
    val chapterNumber: Int,
    val verseNumber: Int?,
    val count: Int,
)

// Why: one option of a list's filter menu (Books, Episodes), keyed as its presenter names the type.
class JsFilterOption internal constructor(
    val type: String,
    val isSelected: Boolean,
    // Why: the titled group the menu shows the option in, null where the menu has one run of options.
    val group: String?,
)

/*
 * Why: the JS analogue of NativeViewModels.createBooks(): React reaches the books' ViewModel through this presenter,
 * which maps its state to exported types and clears its ViewModelHolder on dispose(). Only the events the web screen
 * sends have a method: the testament menu is a segmented toggle on the web. Opening a book navigates through the shared
 * back stack, which NavigationPresenter draws.
 */
class BooksPresenter {
    private val holder = ViewModelHolder(BooksViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: null while the books load, and while the books table is still empty.
    fun observeState(onChange: (JsBooksState?) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    // Why: a search, filter, sort, testament or layout change asks the screen to show the books from the top.
    fun observeScrollToTop(onScrollToTop: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                BooksUiAction.ScrollToTop -> onScrollToTop()

                is BooksUiAction.StartVoiceRecognition,
                BooksUiAction.StopVoiceRecognition,
                BooksUiAction.OpenMicrophoneSettings,
                -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    // Why: the browser's speech recognition runs in TypeScript, which starts and stops it when the ViewModel asks.
    fun observeVoiceRecognition(
        onStart: (languageTag: String, microphoneId: String?) -> Unit,
        onStop: () -> Unit,
    ): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is BooksUiAction.StartVoiceRecognition -> onStart(action.languageTag, action.microphoneId)
                BooksUiAction.StopVoiceRecognition -> onStop()
                BooksUiAction.ScrollToTop, BooksUiAction.OpenMicrophoneSettings -> Unit
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleVoiceSearchClick() {
        send(BooksUiEvent.OnVoiceSearchClick)
    }

    fun handleVoiceSearchRetry() {
        send(BooksUiEvent.OnVoiceSearchRetry)
    }

    fun handleVoiceSearchTranscript(transcript: String) {
        send(BooksUiEvent.OnVoiceSearchTranscript(transcript))
    }

    fun handleVoiceSearchResult(transcript: String) {
        send(BooksUiEvent.OnVoiceSearchResult(transcript))
    }

    fun handleVoiceSearchFailure(failure: String) {
        val type = toVoiceSearchFailureOrNull(failure) ?: return
        send(BooksUiEvent.OnVoiceSearchFailure(type))
    }

    fun handleVoiceSearchCancel() {
        send(BooksUiEvent.OnVoiceSearchCancel)
    }

    fun handleMicrophonesAvailable(
        ids: Array<String>,
        names: Array<String>,
        defaultId: String?,
    ) {
        send(
            BooksUiEvent.OnMicrophonesAvailable(
                microphones = toBookMicrophones(
                    ids = ids,
                    names = names,
                ),
                defaultMicrophoneId = defaultId,
            ),
        )
    }

    fun handlePickedMicrophoneUnavailable() {
        send(BooksUiEvent.OnPickedMicrophoneUnavailable)
    }

    fun handleMicrophoneSelect(microphoneId: String) {
        send(BooksUiEvent.OnMicrophoneSelect(microphoneId))
    }

    fun handleMicrophoneMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) BooksUiEvent.OnMicrophoneMenuOpen else BooksUiEvent.OnMicrophoneMenuDismiss)
    }

    fun handleMicrophoneDeniedDismiss() {
        send(BooksUiEvent.OnMicrophoneDeniedDismiss)
    }

    fun handleSearchQueryChange(query: String) {
        send(BooksUiEvent.OnSearchQueryChange(query))
    }

    // Why: a suggestion no longer on screen (the search changed meanwhile) is ignored, and false tells the field so.
    fun handleSearchSuggestionClick(bookId: String): Boolean {
        val state = holder.viewModel.uiState.value as? BooksUiState.Success ?: return false
        val suggestion = state.searchCorrection?.suggestions?.find { it.id.name == bookId } ?: return false
        send(BooksUiEvent.OnSearchSuggestionClick(suggestion))
        return true
    }

    /*
     * Why: a passage no longer on screen (the search changed meanwhile) is ignored, and false says so. It is found by
     * its title (book, chapter and verses), not its position, so a list that changed meanwhile can't open another one.
     */
    fun handlePassageClick(title: String): Boolean {
        val state = holder.viewModel.uiState.value as? BooksUiState.Success ?: return false
        val passage = state.referencePassages.find { it.title == title } ?: return false
        send(BooksUiEvent.OnPassageClick(passage))
        return true
    }

    // Why: the Enter key opens the first passage when the search text is a reference.
    fun handleSearchSubmit() {
        send(BooksUiEvent.OnSearchSubmit)
    }

    fun handleClearSearch() {
        send(BooksUiEvent.OnClearSearch)
    }

    // Why: an unknown key is ignored rather than guessed, here and below, so a typo in TypeScript changes nothing.
    fun handleTestamentSelect(testament: String) {
        val filter = BookTestamentFilter.entries.find { it.toJsKey() == testament } ?: return
        send(BooksUiEvent.OnTestamentSelect(filter))
    }

    fun handleFilterToggle(filter: String) {
        val type = BookFilterType.entries.find { it.toJsKey() == filter } ?: return
        send(BooksUiEvent.OnToggleFilter(type))
    }

    // Why: the analytics of the filter menu, as Android reports its dropdown opening and closing.
    fun handleFilterMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) BooksUiEvent.OnToggleFilterMenu else BooksUiEvent.OnDismissFilterMenu)
    }

    // Why: a second pick of the selected order clears it, back to the canonical order, as the ViewModel decides.
    fun handleSortOrderSelect(sortOrder: String) {
        val order = NameSortOrder.entries.find { it.toJsKey() == sortOrder } ?: return
        send(BooksUiEvent.OnSortOrderSelect(order))
    }

    // Why: the web's view options menu holds the sort orders, so opening and closing it reports the sort menu's.
    fun handleSortMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) BooksUiEvent.OnToggleSortMenu else BooksUiEvent.OnDismissSortMenu)
    }

    fun handleLayoutSelect(layout: String) {
        val format = BookLayoutFormat.entries.find { it.toJsKey() == layout } ?: return
        send(BooksUiEvent.OnLayoutFormatSelect(format))
    }

    // Why: the event carries the book's presentation model, so the book is looked up in the state the screen shows.
    fun handleBookClick(bookId: String) {
        val state = holder.viewModel.uiState.value as? BooksUiState.Success ?: return
        val book = state.books.find { it.id.name == bookId } ?: return
        send(BooksUiEvent.OnBookClick(book))
    }

    fun handleFavoriteToggle(bookId: String) {
        val id = bookId.toBookIdOrNull() ?: return
        send(BooksUiEvent.OnToggleFavorite(id))
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BooksUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
