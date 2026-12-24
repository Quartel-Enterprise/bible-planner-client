package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult

sealed interface WatchEpisodePlayerUiAction {
    data object Close : WatchEpisodePlayerUiAction

    data class OpenChapter(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : WatchEpisodePlayerUiAction

    data class ShowOpenOnPhoneResult(
        val result: OpenOnPhoneResult,
    ) : WatchEpisodePlayerUiAction
}
