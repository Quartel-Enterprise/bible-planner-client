package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.model.book.BookId

sealed interface WatchEpisodeListUiAction {
    data class OpenPlayer(
        val bookId: BookId,
        val episodeNumber: Int,
    ) : WatchEpisodeListUiAction
}
