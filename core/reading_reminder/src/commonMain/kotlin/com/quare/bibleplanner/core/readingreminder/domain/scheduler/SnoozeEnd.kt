package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlin.time.Duration.Companion.hours

private val snoozeLength = 1.hours
private val latestEnd = LocalTime(
    hour = 23,
    minute = 45,
)

/*
 * Why: an hour from now, and still today: late at night it comes sooner, since after midnight another day's reading
 * is the one to remind of. It leaves the last minutes of the day out because Android may deliver an alarm some ten
 * minutes late, which would fall on the next date. Null from then on, with no time left.
 */
internal fun LocalDateTime.getSnoozeEndOrNull(): LocalDateTime? {
    val secondOfDay = minOf(time.toSecondOfDay() + snoozeLength.inWholeSeconds.toInt(), latestEnd.toSecondOfDay())
    return date.atTime(LocalTime.fromSecondOfDay(secondOfDay)).takeIf { end -> end > this }
}
