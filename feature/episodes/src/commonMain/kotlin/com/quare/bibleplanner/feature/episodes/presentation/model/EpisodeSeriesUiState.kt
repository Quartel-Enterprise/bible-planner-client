package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.model.book.BookId

sealed interface EpisodeSeriesUiState {
    data object Loading : EpisodeSeriesUiState

    data class Loaded(
        val bookId: BookId,
        val bookName: String,
        val coverUrl: String?,
        // Why: false until the setting is read too, when the series keeps the picture it has.
        val areCoverAnimationsEnabled: Boolean,
        val listenedCount: Int,
        val episodeCount: Int,
        val percent: Int,
        val isCompleted: Boolean,
        // Why: the episode count to celebrate, kept until a screen reports it showed it (OnSeriesCompletedShown).
        val pendingCelebrationEpisodeCount: Int?,
        val continueAction: SeriesContinueUiModel?,
        val parts: List<EpisodePartUiModel>,
        // Why: null where the platform keeps no downloads, so the screen offers none.
        val downloads: EpisodeDownloadsUiModel?,
    ) : EpisodeSeriesUiState

    data object NotPublished : EpisodeSeriesUiState

    // Why: App Check refusing the app needs its own message, since checking the connection won't help.
    data class Failed(
        val isAppCheckRejected: Boolean,
        val cause: ConnectionFailureCause?,
    ) : EpisodeSeriesUiState
}
