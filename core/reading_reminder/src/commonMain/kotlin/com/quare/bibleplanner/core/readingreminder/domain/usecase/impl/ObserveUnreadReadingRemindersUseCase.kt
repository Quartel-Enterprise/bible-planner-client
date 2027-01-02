package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.readingreminder.domain.mapper.UnreadReadingRemindersMapper
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveUnreadReadingReminders
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

// Why: by the date each day is planned for, and not by which one is today, which changes while this is followed.
internal class ObserveUnreadReadingRemindersUseCase(
    private val planRepository: PlanRepository,
    private val booksRepository: BooksRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val unreadReadingRemindersMapper: UnreadReadingRemindersMapper,
    // Why: each read mark goes over every chapter and every day of the plan, which would take the screen's frames.
    private val mappingDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ObserveUnreadReadingReminders {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<List<PlannedReadingReminderModel>> = planRepository
        .getSelectedReadingPlanFlow()
        .flatMapLatest { readingPlanType ->
            combine(
                getPlansByWeek(readingPlanType),
                /*
                 * Why: the plan already follows the read marks; only a new date of the last reading changes what the
                 * days say, so a mark on the same date doesn't map and plan everything twice.
                 */
                booksRepository
                    .getBooksFlow()
                    .map { books -> unreadReadingRemindersMapper.getLastReadDate(books) }
                    .distinctUntilChanged(),
            ) { weeks, lastReadDate ->
                unreadReadingRemindersMapper.map(
                    weeks = weeks,
                    lastReadDate = lastReadDate,
                    readingPlanType = readingPlanType,
                )
            }
        }.flowOn(mappingDispatcher)
}
