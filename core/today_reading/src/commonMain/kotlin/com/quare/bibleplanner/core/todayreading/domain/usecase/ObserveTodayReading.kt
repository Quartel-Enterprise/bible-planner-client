package com.quare.bibleplanner.core.todayreading.domain.usecase

import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import kotlinx.coroutines.flow.Flow

// Why: today alone, for a platform that can draw again at midnight and needs no days ahead.
fun interface ObserveTodayReading {
    operator fun invoke(): Flow<TodayReadingDayModel>
}
