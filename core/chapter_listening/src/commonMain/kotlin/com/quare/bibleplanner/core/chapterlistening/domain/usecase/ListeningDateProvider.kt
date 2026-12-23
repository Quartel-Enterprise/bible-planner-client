package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toInstant
import kotlin.time.Duration.Companion.milliseconds

class ListeningDateProvider(
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val localDateTimeProvider: LocalDateTimeProvider,
) {
    val today: LocalDate
        get() = localDateTimeProvider
            .getLocalDateTime(currentTimestampProvider.getCurrentTimestamp())
            .date

    // Why: the server works out the person's day from its own clock, and only the offset is the device's to tell.
    val utcOffsetMinutes: Int
        get() {
            val timestamp = currentTimestampProvider.getCurrentTimestamp()
            val localTimestamp = localDateTimeProvider
                .getLocalDateTime(timestamp)
                .toInstant(UtcOffset.ZERO)
                .toEpochMilliseconds()
            return (localTimestamp - timestamp).milliseconds.inWholeMinutes.toInt()
        }
}
