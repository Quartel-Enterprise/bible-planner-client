package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.ObserveAccountVersionId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveUpcomingChaptersUseCase(
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val observeAccountVersionId: ObserveAccountVersionId,
) : ObserveUpcomingChapters {
    override fun invoke(): Flow<List<ChapterRef>> = combine(
        observeSelectedPlan(),
        observeAccountVersionId(),
        SelectedPlanModel::toUpcomingChapters,
    ).distinctUntilChanged()
}
