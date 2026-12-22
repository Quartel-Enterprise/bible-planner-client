package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class GetFinalTimestampAfterEditionUseCase(
    private val timeZoneProvider: TimeZoneProvider,
) {
    private val startOfDay = LocalTime(
        hour = 0,
        minute = 0,
    )

    /*
     * Why: the time of day is a wall clock reading, not time elapsed since the day started; adding it to the start
     * of the day lands an hour off on the day daylight saving starts or ends.
     */
    operator fun invoke(
        selectedLocalDate: LocalDate,
        timeOfDay: LocalTime = startOfDay,
    ): Long = LocalDateTime(
        date = selectedLocalDate,
        time = timeOfDay,
    ).toTimestampIn(timeZoneProvider.getTimeZone())
}
