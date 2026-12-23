package com.quare.bibleplanner.wear.glance

import java.time.Duration
import java.time.ZonedDateTime

private const val MAX_FRESH_HOURS = 1L
private const val MIN_FRESH_MILLIS = 1_000L

/*
 * Why: at midnight today's reading becomes another one, or late, with nothing in the app changing. During the day the
 * hourly drawing is what brings a reading marked on another device while the app is closed. At least a second, since
 * a Tile reads 0 as never asking again.
 */
internal fun ZonedDateTime.toGlanceFreshnessMillis(): Long = minOf(
    getDurationUntilMidnight(),
    Duration.ofHours(MAX_FRESH_HOURS),
).toMillis().coerceAtLeast(MIN_FRESH_MILLIS)

internal fun ZonedDateTime.getDurationUntilMidnight(): Duration = Duration.between(
    this,
    toLocalDate().plusDays(1).atStartOfDay(zone),
)
