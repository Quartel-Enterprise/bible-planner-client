package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkDueDayRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkTodayWidgetDay
import com.quare.bibleplanner.core.todayreading.domain.usecase.PrepareReadingData

internal class MarkTodayWidgetDayUseCase(
    private val prepareReadingData: PrepareReadingData,
    private val markDueDayRead: MarkDueDayRead,
) : MarkTodayWidgetDay {
    override suspend fun invoke(day: PlanDayLocationModel): Boolean {
        prepareReadingData()
        return markDueDayRead(
            day = day,
            source = SOURCE_VALUE,
        )
    }

    private companion object {
        const val SOURCE_VALUE = "home_widget"
    }
}
