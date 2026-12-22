package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.TimeZone

/*
 * Why: a browser and the JVM tell nobody that the time zone changed. A browser's screens follow it on the next
 * state; the JVM keeps the zone it started in until it restarts.
 */
internal class SystemTimeZoneWithoutChanges : ObserveSystemTimeZone {
    override fun invoke(): Flow<TimeZone> = emptyFlow<Unit>().toSystemTimeZone()
}
