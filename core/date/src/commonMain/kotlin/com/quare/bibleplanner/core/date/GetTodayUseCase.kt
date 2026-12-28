package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate

class GetTodayUseCase(
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val localDateTimeProvider: LocalDateTimeProvider,
) : GetToday {
    override fun invoke(): LocalDate = localDateTimeProvider
        .getLocalDateTime(currentTimestampProvider.getCurrentTimestamp())
        .date
}
