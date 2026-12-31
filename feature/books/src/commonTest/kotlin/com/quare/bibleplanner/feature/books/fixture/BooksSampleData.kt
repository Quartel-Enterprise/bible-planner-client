package com.quare.bibleplanner.feature.books.fixture

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookGroupPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState

internal val genesis = BookPresentationModel(
    id = BookId.GEN,
    name = "Genesis",
    chapterProgressText = "50/50",
    progress = 1f,
    percentageText = "100%",
    isCompleted = true,
    isFavorite = true,
    cover = null,
)

internal val exodus = BookPresentationModel(
    id = BookId.EXO,
    name = "Exodus",
    chapterProgressText = "20/40",
    progress = 0.5f,
    percentageText = "50%",
    isCompleted = false,
    isFavorite = false,
    cover = null,
)

internal val joshua = BookPresentationModel(
    id = BookId.JOS,
    name = "Joshua",
    chapterProgressText = "0/24",
    progress = 0f,
    percentageText = "0%",
    isCompleted = false,
    isFavorite = false,
    cover = null,
)

internal val booksFilterOptions = listOf(
    FilterOptionModel(
        type = BookFilterType.OnlyRead,
        isSelected = false,
    ),
    FilterOptionModel(
        type = BookFilterType.OnlyUnread,
        isSelected = false,
    ),
    FilterOptionModel(
        type = BookFilterType.Favorites,
        isSelected = false,
    ),
)

internal fun booksUiState(): BooksUiState.Success {
    val pentateuch = listOf(genesis, exodus)
    val historical = listOf(joshua)
    return BooksUiState.Success(
        books = pentateuch + historical,
        filteredBooks = pentateuch + historical,
        selectedTestamentFilter = BookTestamentFilter.OldTestament,
        searchQuery = "",
        highlightQuery = "",
        searchCorrection = null,
        referencePassages = emptyList(),
        referenceNotice = null,
        voiceSearch = BookVoiceSearchState.Hidden,
        microphonePicker = null,
        visibleGroups = listOf(
            BookGroupPresentationModel(
                group = BookGroup.Pentateuch,
                books = pentateuch,
            ),
            BookGroupPresentationModel(
                group = BookGroup.HistoricalBooks,
                books = historical,
            ),
        ),
        filterOptions = booksFilterOptions,
        shouldShowTestamentToggle = true,
        isFilterMenuVisible = false,
        isSortMenuVisible = false,
        isTestamentMenuVisible = false,
        sortOrder = null,
        layoutFormat = BookLayoutFormat.List,
        areCoverAnimationsEnabled = false,
    )
}
