package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.windows.bridge.screen.search.toState

internal class BooksMapper {
    fun mapState(state: BooksUiState): BooksState = BooksState(
        loaded = (state as? BooksUiState.Success)?.takeIf { success -> success.books.isNotEmpty() }?.let(::mapLoaded),
    )

    // Why: null for a book, a passage or a suggestion the state no longer has, since the search may have changed meanwhile.
    fun mapEventOrNull(
        event: BooksEvent,
        state: BooksUiState,
    ): BooksUiEvent? {
        val success = state as? BooksUiState.Success
        return when (event) {
            is BooksEvent.Search -> BooksUiEvent.OnSearchQueryChange(event.query)

            is BooksEvent.SelectSuggestion ->
                success
                    ?.searchCorrection
                    ?.suggestions
                    ?.find { suggestion -> suggestion.id == event.bookId }
                    ?.let(BooksUiEvent::OnSearchSuggestionClick)

            is BooksEvent.SelectTestament -> BooksUiEvent.OnTestamentSelect(event.testament)

            BooksEvent.OpenFilters -> BooksUiEvent.OnToggleFilterMenu

            BooksEvent.DismissFilters -> BooksUiEvent.OnDismissFilterMenu

            is BooksEvent.ToggleFilter -> BooksUiEvent.OnToggleFilter(event.filter)

            BooksEvent.OpenSort -> BooksUiEvent.OnToggleSortMenu

            BooksEvent.DismissSort -> BooksUiEvent.OnDismissSortMenu

            is BooksEvent.SelectSortOrder -> BooksUiEvent.OnSortOrderSelect(event.sortOrder)

            is BooksEvent.SelectLayout -> BooksUiEvent.OnLayoutFormatSelect(event.layout)

            is BooksEvent.OpenBook ->
                success
                    ?.books
                    ?.find { book -> book.id == event.bookId }
                    ?.let(BooksUiEvent::OnBookClick)

            is BooksEvent.OpenPassage ->
                success
                    ?.referencePassages
                    ?.find { passage -> passage.title == event.title }
                    ?.let(BooksUiEvent::OnPassageClick)

            BooksEvent.SubmitSearch -> BooksUiEvent.OnSearchSubmit

            is BooksEvent.ToggleFavorite -> BooksUiEvent.OnToggleFavorite(event.bookId)
        }
    }

    // Why: null for the voice search, which this app doesn't have yet.
    fun mapActionOrNull(action: BooksUiAction): BooksAction? = when (action) {
        BooksUiAction.ScrollToTop -> BooksAction.ScrollToTop

        is BooksUiAction.StartVoiceRecognition,
        BooksUiAction.StopVoiceRecognition,
        BooksUiAction.OpenMicrophoneSettings,
        -> null
    }

    private fun mapLoaded(state: BooksUiState.Success): LoadedBooksState = LoadedBooksState(
        testament = state.selectedTestamentFilter,
        searchQuery = state.searchQuery,
        highlightQuery = state.highlightQuery,
        searchCorrection = state.searchCorrection?.toState(BookId::name),
        passages = state.referencePassages.map(::mapPassage),
        referenceNotice = state.referenceNotice?.let(::mapNotice),
        showsGroups = state.shouldShowTestamentToggle,
        groups = state.visibleGroups.map { group ->
            BookGroupState(
                key = group.group.key,
                books = group.books.map(::mapBook),
            )
        },
        filteredBooks = state.filteredBooks.map(::mapBook),
        filters = state.filterOptions.filter { option -> option.isSelected }.map { option -> option.type },
        sortOrder = state.sortOrder,
        layout = state.layoutFormat,
    )

    private fun mapBook(book: BookPresentationModel): BookState = BookState(
        id = book.id.name,
        name = book.name,
        chapterProgressText = book.chapterProgressText,
        progress = book.progress,
        percentageText = book.percentageText,
        isCompleted = book.isCompleted,
        isFavorite = book.isFavorite,
    )

    private fun mapPassage(passage: BookPassageModel): BookPassageState = BookPassageState(
        title = passage.title,
        chapterNumber = passage.chapterNumber,
        chapterCount = passage.chapterCount,
        isChapterRead = passage.isChapterRead,
        textStatus = when (passage.verseText) {
            null -> PassageTextStatus.WholeChapter
            BookPassageVerseText.Loading -> PassageTextStatus.Loading
            BookPassageVerseText.Unavailable -> PassageTextStatus.Unavailable
            BookPassageVerseText.Hidden -> PassageTextStatus.Hidden
            is BookPassageVerseText.Loaded -> PassageTextStatus.Loaded
        },
        verseText = (passage.verseText as? BookPassageVerseText.Loaded)?.text,
    )

    private fun mapNotice(notice: BookReferenceNoticeModel): ReferenceNoticeState = when (notice) {
        is BookReferenceNoticeModel.ChapterNotFound -> ReferenceNoticeState(
            bookName = notice.bookName,
            chapterNumber = notice.chapterNumber,
            verseNumber = null,
            count = notice.chapterCount,
        )

        is BookReferenceNoticeModel.VerseNotFound -> ReferenceNoticeState(
            bookName = notice.bookName,
            chapterNumber = notice.chapterNumber,
            verseNumber = notice.verseNumber,
            count = notice.verseCount,
        )
    }
}
