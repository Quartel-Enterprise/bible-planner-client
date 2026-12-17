package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder

// Why: what the sort and filter menus have on, which the catalog is listed through.
internal data class EpisodeListOptionsModel(
    val activeFilters: Set<EpisodeFilterType>,
    val sortOrder: NameSortOrder?,
    val isFilterMenuVisible: Boolean,
    val isSortMenuVisible: Boolean,
)
