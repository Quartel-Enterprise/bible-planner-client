package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/*
 * Why: phones keep the app suspended for days, so a date read once when a flow starts goes stale in it. Whatever
 * depends on today combines its data with this: today's date at once, then each new one.
 */
fun interface ObserveToday {
    operator fun invoke(): Flow<LocalDate>
}
