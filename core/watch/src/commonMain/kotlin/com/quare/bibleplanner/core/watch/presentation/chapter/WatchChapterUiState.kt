package com.quare.bibleplanner.core.watch.presentation.chapter

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent

sealed interface WatchChapterUiState {
    data object Loading : WatchChapterUiState

    data class Loaded(
        val bookId: BookId,
        val chapterNumber: Int,
        val versionId: String,
        val content: WatchReaderContent,
    ) : WatchChapterUiState
}
