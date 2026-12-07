package com.quare.bibleplanner.feature.books.presentation.model

internal fun BookSortOrder.toAnalyticsValue(): String = when (this) {
    BookSortOrder.AlphabeticalAscending -> "alphabetical_ascending"
    BookSortOrder.AlphabeticalDescending -> "alphabetical_descending"
}
