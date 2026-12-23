package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.model.book.ChapterRef

internal class DownloadUpcomingChaptersUseCase(
    private val downloadChapter: DownloadChapter,
) : DownloadUpcomingChapters {
    // Why: one that fails has already been tried three times, so with no server the others would only spend battery.
    override suspend fun invoke(chapters: List<ChapterRef>) {
        for (chapter in chapters) {
            if (downloadChapter(chapter).isFailure) return
        }
    }
}
