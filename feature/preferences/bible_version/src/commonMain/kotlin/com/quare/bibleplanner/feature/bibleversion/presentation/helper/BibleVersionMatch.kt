package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

// Why: correction is set when nothing matched the search as typed, so ids are those of the closest version's name.
internal data class BibleVersionMatch(
    val ids: Set<String>,
    val correction: SearchCorrectionModel<String>?,
)
