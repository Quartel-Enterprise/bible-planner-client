package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow

/*
 * Why: a date converted for a screen stays in the zone it was converted in. A screen that stays open across a
 * trip collects this and converts again on each emission, which carries no value: the new zone is read from
 * [systemTimeZone]. It emits nothing until the zone changes.
 */
fun interface ObserveTimeZoneChanges {
    operator fun invoke(): Flow<Unit>
}
