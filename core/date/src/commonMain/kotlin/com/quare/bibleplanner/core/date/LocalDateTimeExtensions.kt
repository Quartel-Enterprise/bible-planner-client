package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

fun LocalDateTime.toLocalDate(): LocalDate = LocalDate(
    year = year,
    month = month,
    day = day,
)

fun LocalDate.toTimestampUTC(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

/*
 * Why: a time a daylight saving change skips or repeats is read as if the clocks had not moved yet
 * (02:30 skipped becomes 03:30, 01:30 repeated is the first one), which is what kotlinx-datetime did
 * before 0.9.0 made the choice explicit.
 */
fun LocalDateTime.toTimestampIn(timeZone: TimeZone): Long = toInstant(
    timeZone = timeZone,
    onTransition = TransitionHandler.USE_OFFSET_BEFORE,
).toEpochMilliseconds()
