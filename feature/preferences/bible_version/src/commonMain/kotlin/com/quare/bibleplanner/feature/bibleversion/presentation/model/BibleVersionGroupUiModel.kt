package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a list of groups keeps the languages' order on every platform, which a Map loses when it reaches Swift.
data class BibleVersionGroupUiModel(
    val language: Language,
    val versions: List<BibleModel>,
)
