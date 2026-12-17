package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language

// Why: what the person typed and picked; language is null while every language shows.
internal data class BibleVersionFilters(
    val query: String,
    val language: Language?,
    val isDownloadedOnly: Boolean,
) {
    companion object {
        val none = BibleVersionFilters(
            query = "",
            language = null,
            isDownloadedOnly = false,
        )
    }
}
