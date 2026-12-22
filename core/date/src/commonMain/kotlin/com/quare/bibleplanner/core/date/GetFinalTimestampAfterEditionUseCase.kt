package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

class GetFinalTimestampAfterEditionUseCase(
    private val timeZoneProvider: TimeZoneProvider,
) {
    /*
     * Why: the time of day is a wall clock reading, not time elapsed since the day started; adding it to the start
     * of the day lands an hour off on the day daylight saving starts or ends.
     */
    operator fun invoke(
        selectedLocalDate: LocalDate,
        eventDuration: Duration = Duration.ZERO,
    ): Long = LocalDateTime(
        date = selectedLocalDate,
        time = LocalTime.fromNanosecondOfDay(eventDuration.inWholeNanoseconds),
    ).toTimestampIn(timeZoneProvider.getTimeZone())
}
