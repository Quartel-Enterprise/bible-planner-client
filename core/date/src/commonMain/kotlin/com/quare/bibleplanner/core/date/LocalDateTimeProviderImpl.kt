package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/*
 * Why: the time zone is read on every call, since whoever holds this (a repository, a ViewModel) can outlive a trip
 * to another time zone, and would go on converting to the dates of the place the app was opened in. A date already
 * converted stays as it was until its caller converts again: a screen that stays open collects
 * [ObserveTimeZoneChanges] to know when.
 */
internal class LocalDateTimeProviderImpl : LocalDateTimeProvider {
    override fun getLocalDateTime(timestamp: Long): LocalDateTime = Instant
        .fromEpochMilliseconds(timestamp)
        .toLocalDateTime(systemTimeZone)
}
