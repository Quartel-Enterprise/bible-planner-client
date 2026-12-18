package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType

// Why: everything the match reads, so the matcher reuses its last result while only a download's progress changes.
internal data class MatchKey(
    val query: String,
    val activeFilters: Set<BibleVersionFilterType>,
    val pinnedVersionId: String?,
    val versions: List<MatchedVersion>,
)
