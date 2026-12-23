package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.plan.domain.repository.PlanRepository
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlansByWeekUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatus
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes

internal class ObserveWatchPlanUseCase(
    private val planRepository: PlanRepository,
    private val getPlansByWeek: GetPlansByWeekUseCase,
    private val resolvePlanStatus: ResolvePlanStatus,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val localDateTimeProvider: LocalDateTimeProvider,
    private val appForegroundStateHolder: AppForegroundStateHolder,
) : ObserveWatchPlan {
    private val dayCheckInterval = 1.minutes

    // Why: GetPlansByWeekUseCase reads today once, and a watch app left open crosses midnight.
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<WatchPlanModel> = combine(
        planRepository.getSelectedReadingPlanFlow().distinctUntilChanged(),
        observeToday(),
    ) { readingPlanType, _ -> readingPlanType }
        .flatMapLatest { readingPlanType ->
            getPlansByWeek(readingPlanType).map { weeks ->
                WatchPlanModel(
                    readingPlanType = readingPlanType,
                    weeks = weeks,
                    status = resolvePlanStatus(weeks),
                )
            }
        }

    // Why: in the background nobody sees the day change, and checking the date would wake the watch every minute.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeToday(): Flow<LocalDate> = appForegroundStateHolder.isForeground
        .flatMapLatest { isForeground -> if (isForeground) observeDate() else flowOf(getToday()) }
        .distinctUntilChanged()

    private fun observeDate(): Flow<LocalDate> = flow {
        while (true) {
            emit(getToday())
            delay(dayCheckInterval)
        }
    }

    private fun getToday(): LocalDate =
        localDateTimeProvider.getLocalDateTime(currentTimestampProvider.getCurrentTimestamp()).date
}
