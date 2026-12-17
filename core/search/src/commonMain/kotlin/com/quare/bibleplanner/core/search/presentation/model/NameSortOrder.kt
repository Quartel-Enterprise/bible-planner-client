package com.quare.bibleplanner.core.search.presentation.model

// Why: no order picked (null where a screen holds one) keeps the list's own order, the Bible's for books and series.
enum class NameSortOrder {
    AlphabeticalAscending,
    AlphabeticalDescending,
}
