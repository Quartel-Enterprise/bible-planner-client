package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

sealed interface BibleVersionsUiState {
    data object Loading : BibleVersionsUiState

    /*
     * Why: groups holds only the versions the search and the filters keep; searchCorrection is set when a typo shows
     * the closest name's versions instead. filterOptions lists the downloaded filter, then every language there is a
     * version of (the app's language first), as the shared filter menu draws them. isSyncEnabled says whether the
     * version picked here is the one of the other devices too, which only means something logged in.
     */
    data class Success(
        val groups: List<BibleVersionGroupUiModel>,
        val searchQuery: String,
        val searchCorrection: SearchCorrectionModel<String>?,
        val filterOptions: List<FilterOptionModel<BibleVersionFilterType>>,
        val isFilterMenuVisible: Boolean,
        val isSyncEnabled: Boolean,
        val isLoggedIn: Boolean,
    ) : BibleVersionsUiState {
        val isFiltering: Boolean = filterOptions.any(FilterOptionModel<BibleVersionFilterType>::isSelected)

        // Why: nothing matched what was typed or picked, so the screen offers to clear it instead of the list.
        val hasNoResults: Boolean = groups.isEmpty()
    }

    data class Error(
        val cause: ConnectionFailureCause?,
    ) : BibleVersionsUiState
}
