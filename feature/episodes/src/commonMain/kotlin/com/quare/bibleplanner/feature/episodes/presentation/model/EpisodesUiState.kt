package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState

sealed interface EpisodesUiState {
    data object Loading : EpisodesUiState

    /*
     * Why: continueListening is null while searching, so the results start right under the search field.
     * hasFailedSeries shows a row to try again the series that couldn't be loaded beside the ones that did.
     * searchEpisodes are the episodes a Bible reference points at, listed above their series; searchNotice tells a
     * reference to a chapter or verse the book doesn't have, and searchCorrection the closest name to a typo.
     */
    data class Loaded(
        val searchQuery: String,
        val continueListening: EpisodesContinueUiModel?,
        val groups: List<EpisodeBookGroupUiModel>,
        val searchEpisodes: List<EpisodeSearchEpisodeUiModel>,
        val searchNotice: BookReferenceNoticeModel?,
        val searchCorrection: BookSearchCorrectionModel?,
        val isSearchEmpty: Boolean,
        val hasFailedSeries: Boolean,
        val voiceSearch: BookVoiceSearchState,
        val microphonePicker: BookMicrophonePickerModel?,
    ) : EpisodesUiState

    // Why: App Check refusing the app needs its own message, since checking the connection won't help.
    data class Failed(
        val isAppCheckRejected: Boolean,
    ) : EpisodesUiState
}
