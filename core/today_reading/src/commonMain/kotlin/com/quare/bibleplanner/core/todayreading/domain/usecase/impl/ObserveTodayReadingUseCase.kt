package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.todayreading.domain.mapper.TodayReadingDaysMapper
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveTodayReadingUseCase(
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val todayReadingDaysMapper: TodayReadingDaysMapper,
) : ObserveTodayReading {
    override fun invoke(): Flow<TodayReadingDayModel> = observeSelectedPlan()
        .map(todayReadingDaysMapper::mapToday)
        .distinctUntilChanged()
}
