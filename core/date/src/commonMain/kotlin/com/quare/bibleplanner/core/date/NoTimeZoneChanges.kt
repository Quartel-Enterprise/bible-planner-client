package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// Why: a browser and the JVM tell nobody that the time zone changed, so their screens follow it on the next state.
internal class NoTimeZoneChanges : ObserveTimeZoneChanges {
    override fun invoke(): Flow<Unit> = emptyFlow()
}
