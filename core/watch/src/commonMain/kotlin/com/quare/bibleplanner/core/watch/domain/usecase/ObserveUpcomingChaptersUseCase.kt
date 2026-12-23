package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.ObserveAccountVersionId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveUpcomingChaptersUseCase(
    private val observeWatchPlan: ObserveWatchPlan,
    private val observeAccountVersionId: ObserveAccountVersionId,
) : ObserveUpcomingChapters {
    override fun invoke(): Flow<List<ChapterRef>> = combine(
        observeWatchPlan(),
        observeAccountVersionId(),
        WatchPlanModel::toUpcomingChapters,
    ).distinctUntilChanged()
}
