package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.model.book.BookId

sealed interface WatchEpisodesUiAction {
    data object OpenEpisodeList : WatchEpisodesUiAction

    data class OpenPlayer(
        val bookId: BookId,
        val episodeNumber: Int,
    ) : WatchEpisodesUiAction
}
