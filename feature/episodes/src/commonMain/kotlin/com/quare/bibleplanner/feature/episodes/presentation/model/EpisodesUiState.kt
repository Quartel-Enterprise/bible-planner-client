package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

sealed interface EpisodesUiState {
    data object Loading : EpisodesUiState

    /*
     * Why: continueListening is null while searching, so the results start right under the search field.
     * hasFailedSeries shows a row to try again the series that couldn't be loaded beside the ones that did.
     * searchEpisodes are the episodes a Bible reference points at, listed above their series; searchNotice tells a
     * reference to a chapter or verse the book doesn't have, and searchCorrection the closest name to a typo.
     * With a sortOrder on, sortedBooks lists the series by name in place of the Bible's groups, which are then empty.
     * isFilterEmpty tells that the filters, with no search, leave no series.
     * areCoverAnimationsEnabled is false until the setting is read too, when each series keeps the picture it has.
     */
    data class Loaded(
        val searchQuery: String,
        val continueListening: EpisodesContinueUiModel?,
        val groups: List<EpisodeBookGroupUiModel>,
        val searchEpisodes: List<EpisodeSearchEpisodeUiModel>,
        val searchNotice: BookReferenceNoticeModel?,
        val searchCorrection: SearchCorrectionModel<BookId>?,
        val isSearchEmpty: Boolean,
        val isFilterEmpty: Boolean,
        val sortOrder: NameSortOrder?,
        val sortedBooks: List<EpisodeBookUiModel>,
        val isSortMenuVisible: Boolean,
        val filterOptions: List<FilterOptionModel<EpisodeFilterType>>,
        val isFilterMenuVisible: Boolean,
        val hasFailedSeries: Boolean,
        val areCoverAnimationsEnabled: Boolean,
        val voiceSearch: BookVoiceSearchState,
        val microphonePicker: BookMicrophonePickerModel?,
    ) : EpisodesUiState

    // Why: App Check refusing the app needs its own message, since checking the connection won't help.
    data class Failed(
        val isAppCheckRejected: Boolean,
        val cause: ConnectionFailureCause?,
    ) : EpisodesUiState
}
