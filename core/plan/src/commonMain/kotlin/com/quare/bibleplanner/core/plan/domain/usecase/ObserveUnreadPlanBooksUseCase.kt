package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

internal class ObserveUnreadPlanBooksUseCase(
    private val planRepository: PlanRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val resolvePlanStatus: ResolvePlanStatus,
    private val getToday: GetToday,
) : ObserveUnreadPlanBooks {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<List<BookId>> = planRepository
        .getSelectedReadingPlanFlow()
        .distinctUntilChanged()
        .flatMapLatest { readingPlanType -> getPlansByWeek(readingPlanType) }
        .map { weeks ->
            val status = resolvePlanStatus(
                weeks = weeks,
                today = getToday(),
            )
            status.nextDay
                ?.takeIf { status.readDays > 0 }
                ?.passages
                .orEmpty()
                .filterNot(PassageModel::isRead)
                .map(PassageModel::bookId)
                .distinct()
        }.distinctUntilChanged()
}
