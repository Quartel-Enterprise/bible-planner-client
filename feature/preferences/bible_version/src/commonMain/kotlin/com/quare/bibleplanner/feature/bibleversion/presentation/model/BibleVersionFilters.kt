package com.quare.bibleplanner.feature.bibleversion.presentation.model

/*
 * Why: what the person typed and picked, and whether the filter menu is open. pinnedVersionId is the "Did you mean"
 * suggestion tapped last, which shows that version alone while the query is still its name.
 */
internal data class BibleVersionFilters(
    val query: String,
    val activeFilters: Set<BibleVersionFilterType>,
    val pinnedVersionId: String?,
    val isFilterMenuVisible: Boolean,
)
