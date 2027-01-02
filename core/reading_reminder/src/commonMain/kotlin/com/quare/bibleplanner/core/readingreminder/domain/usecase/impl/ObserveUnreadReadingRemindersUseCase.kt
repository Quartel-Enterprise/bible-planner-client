package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.readingreminder.domain.mapper.UnreadReadingRemindersMapper
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveUnreadReadingReminders
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

// Why: by the date each day is planned for, and not by which one is today, which changes while this is followed.
internal class ObserveUnreadReadingRemindersUseCase(
    private val planRepository: PlanRepository,
    private val booksRepository: BooksRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val unreadReadingRemindersMapper: UnreadReadingRemindersMapper,
) : ObserveUnreadReadingReminders {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<List<PlannedReadingReminderModel>> = planRepository
        .getSelectedReadingPlanFlow()
        .flatMapLatest { readingPlanType ->
            combine(
                getPlansByWeek(readingPlanType),
                booksRepository.getBooksFlow(),
            ) { weeks, books ->
                unreadReadingRemindersMapper.map(
                    weeks = weeks,
                    books = books,
                    readingPlanType = readingPlanType,
                )
            }
        }
}
