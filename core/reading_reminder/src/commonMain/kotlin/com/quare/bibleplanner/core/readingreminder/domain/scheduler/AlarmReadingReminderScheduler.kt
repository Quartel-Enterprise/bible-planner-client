package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.date.TimeZoneProvider
import com.quare.bibleplanner.core.date.toTimestampIn
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.usecase.GetTodayReadingReminder
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/*
 * Why: the reminder on a platform that wakes the app at a time (Android). One alarm is set at a time; what the
 * reading looks like is only asked when it goes off, so nothing has to follow the plan or the read marks. The last
 * date settled is kept because no alarm tells once a day by itself: a trip west lives the same hour twice, two wake
 * ups can come together, and a phone that was off at the hour still owes that day's reminder when it is turned on.
 * The device's clock decides, since it is the one the alarm and the person both go by.
 */
class AlarmReadingReminderScheduler(
    private val repository: ReadingReminderRepository,
    private val getTodayReadingReminder: GetTodayReadingReminder,
    private val alarm: ReadingReminderAlarm,
    private val notifier: ReadingReminderNotifier,
    private val timeZoneProvider: TimeZoneProvider,
    private val clock: Clock,
) : ReadingReminderScheduler {
    private val mutex = Mutex()

    override suspend fun onSettingsChange() {
        mutex.withLock {
            repository.setChangedAt(clock.now())
            setNextAlarm()
        }
    }

    // Why: a reminder still owed today gets an alarm already past, which goes off at once.
    override suspend fun onAppOpen() {
        mutex.withLock { setNextAlarm() }
    }

    // Why: the alarm went off, or the phone restarted or moved its clock, which can leave the hour behind.
    suspend fun onWakeUp() {
        mutex.withLock {
            val settings = getSettings()
            val today = getToday()
            if (settings.isEnabled && isOwed(today, settings.time) &&
                getTriggerAt(today, settings.time) <= clock.now()
            ) {
                // Why: settled before it is shown, so one that fails isn't tried over and over by an alarm in the past.
                repository.setSettledDate(today)
                suspendRunCatching { getTodayReadingReminder()?.let(notifier::show) }
                    .onFailure { error -> Logger.e(error) { "Failed to show the reading reminder" } }
            }
            setNextAlarm()
        }
    }

    private suspend fun setNextAlarm() {
        val settings = getSettings()
        if (settings.isEnabled) {
            val nextDate = generateSequence(getToday()) { date -> date.plus(DatePeriod(days = 1)) }
                .first { date -> isOwed(date, settings.time) }
            alarm.set(getTriggerAt(nextDate, settings.time).toEpochMilliseconds())
        } else {
            alarm.cancel()
        }
    }

    private suspend fun getSettings(): ReadingReminderSettingsModel = repository.observeSettings().first()

    private suspend fun isOwed(
        date: LocalDate,
        time: LocalTime,
    ): Boolean = !isSettled(date) && !isPastWhenChosen(date, time)

    // Why: a trip west can go back to the date before the last one settled; further ahead, the clock was wrong then.
    private suspend fun isSettled(date: LocalDate): Boolean {
        val settledDate = repository.getSettledDate() ?: return false
        val tomorrow = getToday().plus(DatePeriod(days = 1))
        return settledDate <= tomorrow && date <= settledDate
    }

    // Why: turning it on, or choosing an hour already past, asks for the next day's reminder and not for one right now.
    private suspend fun isPastWhenChosen(
        date: LocalDate,
        time: LocalTime,
    ): Boolean {
        val changedAt = repository.getChangedAt() ?: return false
        return changedAt <= clock.now() && getTriggerAt(date, time) <= changedAt
    }

    private fun getToday(): LocalDate = clock
        .now()
        .toLocalDateTime(timeZoneProvider.getTimeZone())
        .date

    private fun getTriggerAt(
        date: LocalDate,
        time: LocalTime,
    ): Instant = Instant.fromEpochMilliseconds(date.atTime(time).toTimestampIn(timeZoneProvider.getTimeZone()))
}
