package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/*
 * Why: a browser and the JVM tell nobody that the time zone changed. A browser's screens follow it on the next
 * state; the JVM keeps the zone it started in until it restarts.
 */
internal class NoTimeZoneChanges : ObserveTimeZoneChanges {
    override fun invoke(): Flow<Unit> = emptyFlow()
}
