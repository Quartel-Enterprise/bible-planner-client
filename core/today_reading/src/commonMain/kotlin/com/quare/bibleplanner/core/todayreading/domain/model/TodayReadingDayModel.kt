package com.quare.bibleplanner.core.todayreading.domain.model

import kotlinx.datetime.LocalDate

data class TodayReadingDayModel(
    val date: LocalDate,
    val reading: TodayReadingModel,
    val planProgress: Double,
)
