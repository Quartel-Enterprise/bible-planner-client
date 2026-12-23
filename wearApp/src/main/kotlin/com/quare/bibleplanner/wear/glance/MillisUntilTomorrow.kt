package com.quare.bibleplanner.wear.glance

import java.time.Duration
import java.time.ZonedDateTime

// Why: at midnight today's reading becomes another one, or late, with nothing in the app changing.
internal fun ZonedDateTime.toMillisUntilTomorrow(): Long = Duration
    .between(this, toLocalDate().plusDays(1).atStartOfDay(zone))
    .toMillis()
