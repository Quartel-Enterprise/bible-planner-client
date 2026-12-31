package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.windows.bridge.screen.cover.toState

internal class BookDetailsMapper(
    private val getSynopsis: (BookId, Language) -> String,
) {
    fun mapState(
        state: BookDetailsUiState,
        language: Language,
    ): BookDetailsState = BookDetailsState(
        loaded = when (state) {
            BookDetailsUiState.Loading -> null

            is BookDetailsUiState.Success -> LoadedBookDetailsState(
                bookId = state.id.name,
                groupKey = state.bookGroup.key,
                synopsis = getSynopsis(state.id, language),
                chapters = state.chapters.map { chapter ->
                    ChapterState(
                        number = chapter.number,
                        isRead = chapter.isRead,
                    )
                },
                progress = state.progress,
                readPercentage = state.readPercentage,
                readChaptersCount = state.readChaptersCount,
                areAllChaptersRead = state.areAllChaptersRead,
                isFavorite = state.isFavorite,
                isSynopsisExpanded = state.isSynopsisExpanded,
                isConfirmingUnmarkAll = state.isConfirmingUnmarkAll,
                cover = state.cover?.toState(),
                areCoverAnimationsEnabled = state.areCoverAnimationsEnabled,
                coverPassages = state.coverPassages.map { it.reference },
                isFinalePlaying = state.isFinalePlaying,
            )
        },
    )

    fun mapEvent(event: BookDetailsEvent): BookDetailsUiEvent = when (event) {
        BookDetailsEvent.ToggleFavorite -> BookDetailsUiEvent.OnToggleFavorite
        BookDetailsEvent.ToggleSynopsis -> BookDetailsUiEvent.OnToggleSynopsisExpanded
        BookDetailsEvent.ToggleAllChapters -> BookDetailsUiEvent.OnToggleAllChapters
        BookDetailsEvent.ConfirmUnmarkAll -> BookDetailsUiEvent.OnUnmarkAllConfirm
        BookDetailsEvent.DismissUnmarkAll -> BookDetailsUiEvent.OnUnmarkAllDismiss
        is BookDetailsEvent.OpenChapter -> BookDetailsUiEvent.OnChapterClick(event.chapterNumber)
        is BookDetailsEvent.OpenCoverPassage -> BookDetailsUiEvent.OnCoverPassageClick(event.reference)
        BookDetailsEvent.EndFinale -> BookDetailsUiEvent.OnFinaleEnd
        BookDetailsEvent.FailCover -> BookDetailsUiEvent.OnCoverFail
        BookDetailsEvent.ReplayFinale -> BookDetailsUiEvent.OnCoverClick
        BookDetailsEvent.Back -> BookDetailsUiEvent.OnBackClick
    }
}
