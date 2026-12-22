package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone

/*
 * Why: a date converted for a screen stays in the zone it was converted in. A screen that stays open across a
 * trip combines its state with this and converts again on each emission: the device's time zone at the start,
 * then each one it changes to.
 */
fun interface ObserveSystemTimeZone {
    operator fun invoke(): Flow<TimeZone>
}
