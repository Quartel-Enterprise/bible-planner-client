package com.quare.bibleplanner.core.date

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.minutes

class ObserveTodayUseCase(
    private val getToday: GetToday,
    private val appForegroundStateHolder: AppForegroundStateHolder,
) : ObserveToday {
    private val dayCheckInterval = 1.minutes

    // Why: in the background nobody sees the day change, and checking the date would wake the device every minute.
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<LocalDate> = appForegroundStateHolder.isForeground
        .flatMapLatest { isForeground -> if (isForeground) observeDateEveryInterval() else flowOf(getToday()) }
        .distinctUntilChanged()

    /*
     * Why: a single wait until midnight would miss a change of time zone or of the clock, and a suspended process
     * stops counting it.
     */
    private fun observeDateEveryInterval(): Flow<LocalDate> = flow {
        while (true) {
            emit(getToday())
            delay(dayCheckInterval)
        }
    }
}
