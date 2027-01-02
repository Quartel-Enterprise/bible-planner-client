package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReadingDays
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveTodayReadingDaysUseCase(
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val todayReadingDaysMapper: TodayReadingDaysMapper,
) : ObserveTodayReadingDays {
    override fun invoke(): Flow<List<TodayReadingDayModel>> = observeSelectedPlan()
        .map(todayReadingDaysMapper::map)
        .distinctUntilChanged()
}
