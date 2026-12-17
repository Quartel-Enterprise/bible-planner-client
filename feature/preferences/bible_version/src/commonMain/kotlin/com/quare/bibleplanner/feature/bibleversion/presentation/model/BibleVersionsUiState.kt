package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language

sealed interface BibleVersionsUiState {
    data object Loading : BibleVersionsUiState

    /*
     * Why: groups holds only the versions the search and the filters keep, in the order of languageOptions, which
     * lists every language there is a version of (the app's language first) for the language filter.
     */
    data class Success(
        val groups: List<BibleVersionGroupUiModel>,
        val searchQuery: String,
        val languageOptions: List<Language>,
        val selectedLanguage: Language?,
        val isDownloadedOnly: Boolean,
    ) : BibleVersionsUiState {
        val isFiltering: Boolean = selectedLanguage != null || isDownloadedOnly

        // Why: nothing matched what was typed or picked, so the screen offers to clear it instead of the list.
        val hasNoResults: Boolean = groups.isEmpty()
    }

    data object Error : BibleVersionsUiState
}
