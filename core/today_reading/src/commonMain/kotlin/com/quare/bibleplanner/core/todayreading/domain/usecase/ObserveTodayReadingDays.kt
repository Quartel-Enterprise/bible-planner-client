package com.quare.bibleplanner.core.todayreading.domain.usecase

import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import kotlinx.coroutines.flow.Flow

// Why: today and the days after it, of whoever uses the app, with an account or without one.
fun interface ObserveTodayReadingDays {
    operator fun invoke(): Flow<List<TodayReadingDayModel>>
}
