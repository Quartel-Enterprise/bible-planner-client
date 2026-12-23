package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import kotlinx.coroutines.flow.first

internal class DownloadUpcomingChaptersUseCase(
    private val observeWatchPlan: ObserveWatchPlan,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val downloadChapter: DownloadChapter,
) : DownloadUpcomingChapters {
    // Why: one that fails has already been tried three times, so with no server the others would only spend battery.
    override suspend fun invoke() {
        val chapters = observeWatchPlan()
            .first()
            .toUpcomingChapters(getSelectedVersionId().first())
        for (chapter in chapters) {
            if (downloadChapter(chapter).isFailure) return
        }
    }
}
