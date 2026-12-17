package com.quare.bibleplanner.feature.bibleversion.presentation.model

// Why: what the person typed and picked, and whether the filter menu is open.
internal data class BibleVersionFilters(
    val query: String,
    val activeFilters: Set<BibleVersionFilterType>,
    val isFilterMenuVisible: Boolean,
)
