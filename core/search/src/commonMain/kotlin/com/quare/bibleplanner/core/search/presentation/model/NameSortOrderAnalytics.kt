package com.quare.bibleplanner.core.search.presentation.model

fun NameSortOrder.toAnalyticsValue(): String = when (this) {
    NameSortOrder.AlphabeticalAscending -> "alphabetical_ascending"
    NameSortOrder.AlphabeticalDescending -> "alphabetical_descending"
}
