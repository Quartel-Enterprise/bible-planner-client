package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterOption
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookGroupPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState

/*
 * Why: the mapping of BooksPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there). Until the app content fills the books table (the first load, or
 * offline before it can), Success has no book at all, which the web shows as loading rather than as a search or filter
 * that matched nothing.
 */
internal fun BooksUiState.toJs(): JsBooksState? = when (this) {
    BooksUiState.Loading -> null
    is BooksUiState.Success -> if (books.isEmpty()) null else toJsState()
}

private fun BooksUiState.Success.toJsState(): JsBooksState = JsBooksState(
    testament = selectedTestamentFilter.toJsKey(),
    searchQuery = searchQuery,
    highlightQuery = highlightQuery,
    searchCorrection = searchCorrection?.toJs(),
    passages = referencePassages.map { it.toJs() }.toTypedArray(),
    referenceNotice = referenceNotice?.toJs(),
    voiceSearch = voiceSearch.toJsKey(),
    voiceTranscript = (voiceSearch as? BookVoiceSearchState.Listening)?.transcript.orEmpty(),
    microphonePicker = microphonePicker?.toJs(),
    showsTestamentToggle = shouldShowTestamentToggle,
    groups = visibleGroups.map { it.toJs() }.toTypedArray(),
    filteredBooks = filteredBooks.toJs(),
    filters = filterOptions.map { it.toJs() }.toTypedArray(),
    sortOrder = sortOrder?.toJsKey(),
    layout = layoutFormat.toJsKey(),
)

private fun BookPassageModel.toJs(): JsBookPassage = JsBookPassage(
    bookId = bookId.name,
    title = title,
    chapterNumber = chapterNumber,
    chapterCount = chapterCount,
    isChapterRead = isChapterRead,
    verseTextState = when (verseText) {
        null -> "chapter"
        BookPassageVerseText.Loading -> "loading"
        BookPassageVerseText.Unavailable -> "unavailable"
        BookPassageVerseText.Hidden -> "hidden"
        is BookPassageVerseText.Loaded -> "loaded"
    },
    verseText = (verseText as? BookPassageVerseText.Loaded)?.text,
)

private fun BookReferenceNoticeModel.toJs(): JsBookReferenceNotice = when (this) {
    is BookReferenceNoticeModel.ChapterNotFound -> JsBookReferenceNotice(
        kind = "chapter",
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumber = null,
        count = chapterCount,
    )

    is BookReferenceNoticeModel.VerseNotFound -> JsBookReferenceNotice(
        kind = "verse",
        bookName = bookName,
        chapterNumber = chapterNumber,
        verseNumber = verseNumber,
        count = verseCount,
    )
}

private fun BookSearchCorrectionModel.toJs(): JsBookSearchCorrection = JsBookSearchCorrection(
    shownName = shownName,
    typedQuery = typedQuery,
    suggestions = suggestions
        .map { suggestion ->
            JsBookSuggestion(
                id = suggestion.id.name,
                name = suggestion.name,
            )
        }.toTypedArray(),
)

private fun BookGroupPresentationModel.toJs(): JsBookGroup = JsBookGroup(
    key = group.key,
    testament = group.testament.toJsKey(),
    books = books.toJs(),
)

private fun List<BookPresentationModel>.toJs(): Array<JsBook> = map { book ->
    JsBook(
        id = book.id.name,
        name = book.name,
        chapterProgressText = book.chapterProgressText,
        progress = book.progress.toDouble(),
        percentageText = book.percentageText,
        isCompleted = book.isCompleted,
        isFavorite = book.isFavorite,
    )
}.toTypedArray()

private fun BookFilterOption.toJs(): JsBookFilter = JsBookFilter(
    type = type.toJsKey(),
    isSelected = isSelected,
)

internal fun BookTestament.toJsKey(): String = when (this) {
    BookTestament.OldTestament -> "old"
    BookTestament.NewTestament -> "new"
}

internal fun BookTestamentFilter.toJsKey(): String = testament?.toJsKey() ?: "all"

internal fun BookFilterType.toJsKey(): String = when (this) {
    BookFilterType.OnlyRead -> "only_read"
    BookFilterType.OnlyUnread -> "only_unread"
    BookFilterType.Favorites -> "favorites"
}

internal fun BookSortOrder.toJsKey(): String = when (this) {
    BookSortOrder.AlphabeticalAscending -> "alphabetical_ascending"
    BookSortOrder.AlphabeticalDescending -> "alphabetical_descending"
}

internal fun BookLayoutFormat.toJsKey(): String = when (this) {
    BookLayoutFormat.List -> "list"
    BookLayoutFormat.Grid -> "grid"
    BookLayoutFormat.GridMedium -> "grid_medium"
    BookLayoutFormat.GridDense -> "grid_dense"
}

// Why: the sheet the web draws: "hidden", "listening", "not_understood" or "microphone_denied".
internal fun BookVoiceSearchState.toJsKey(): String = when (this) {
    BookVoiceSearchState.Hidden -> "hidden"
    is BookVoiceSearchState.Listening -> "listening"
    BookVoiceSearchState.NotUnderstood -> "not_understood"
    BookVoiceSearchState.MicrophoneDenied -> "microphone_denied"
}

private fun BookMicrophonePickerModel.toJs(): JsMicrophonePicker = JsMicrophonePicker(
    microphones = microphones
        .map { microphone ->
            JsMicrophone(
                id = microphone.id,
                name = microphone.name,
            )
        }.toTypedArray(),
    selectedId = selectedId,
)
