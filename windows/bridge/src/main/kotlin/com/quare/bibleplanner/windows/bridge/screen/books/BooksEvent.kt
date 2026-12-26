package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BooksEvent {
    @Serializable
    @SerialName("search")
    data class Search(
        val query: String,
    ) : BooksEvent

    @Serializable
    @SerialName("selectSuggestion")
    data class SelectSuggestion(
        val bookId: BookId,
    ) : BooksEvent

    @Serializable
    @SerialName("selectTestament")
    data class SelectTestament(
        val testament: BookTestamentFilter,
    ) : BooksEvent

    @Serializable
    @SerialName("openFilters")
    data object OpenFilters : BooksEvent

    @Serializable
    @SerialName("dismissFilters")
    data object DismissFilters : BooksEvent

    @Serializable
    @SerialName("toggleFilter")
    data class ToggleFilter(
        val filter: BookFilterType,
    ) : BooksEvent

    @Serializable
    @SerialName("openSort")
    data object OpenSort : BooksEvent

    @Serializable
    @SerialName("dismissSort")
    data object DismissSort : BooksEvent

    @Serializable
    @SerialName("selectSortOrder")
    data class SelectSortOrder(
        val sortOrder: NameSortOrder,
    ) : BooksEvent

    @Serializable
    @SerialName("selectLayout")
    data class SelectLayout(
        val layout: BookLayoutFormat,
    ) : BooksEvent

    @Serializable
    @SerialName("openBook")
    data class OpenBook(
        val bookId: BookId,
    ) : BooksEvent

    // Why: by its title, since the search may have changed meanwhile and a position would open another one.
    @Serializable
    @SerialName("openPassage")
    data class OpenPassage(
        val title: String,
    ) : BooksEvent

    // Why: the Enter key opens the first passage.
    @Serializable
    @SerialName("submitSearch")
    data object SubmitSearch : BooksEvent

    @Serializable
    @SerialName("toggleFavorite")
    data class ToggleFavorite(
        val bookId: BookId,
    ) : BooksEvent
}
