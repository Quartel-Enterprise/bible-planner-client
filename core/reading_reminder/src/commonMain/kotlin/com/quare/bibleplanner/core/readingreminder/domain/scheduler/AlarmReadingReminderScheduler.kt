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
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/*
 * Why: the reminder on a platform that wakes the app at a time (Android). One alarm is set at a time, for the date
 * kept as the next one; what the reading looks like is only asked when it goes off, so nothing has to follow the
 * plan or the read marks. Keeping the date is what makes it once a day: a trip west lives the same hour twice, and a
 * phone that was off at the hour still owes that day's reminder when it is turned on. The device's clock decides,
 * since it is the one the alarm and the person both go by.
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

    // Why: the system may hold an inexact alarm for a while, past midnight when the hour is late at night.
    private val longestAlarmDelay = 1.hours

    override suspend fun onSettingsChange() {
        mutex.withLock {
            setNextAlarm(
                settings = getSettings(),
                keptDate = null,
            )
        }
    }

    override suspend fun onAppOpen() {
        mutex.withLock {
            setNextAlarm(
                settings = getSettings(),
                keptDate = repository.getNextDate(),
            )
        }
    }

    // Why: the alarm went off, or the phone restarted or moved its clock, which can leave the hour behind.
    suspend fun onWakeUp() {
        mutex.withLock {
            val settings = getSettings()
            val keptDate = repository.getNextDate()
            if (settings.isEnabled && keptDate != null && isDue(keptDate, settings)) {
                suspendRunCatching { getTodayReadingReminder()?.let(notifier::show) }
                    .onFailure { error -> Logger.e(error) { "Failed to show the reading reminder" } }
            }
            setNextAlarm(
                settings = settings,
                keptDate = keptDate,
            )
        }
    }

    private suspend fun getSettings(): ReadingReminderSettingsModel = repository.observeSettings().first()

    private fun isDue(
        date: LocalDate,
        settings: ReadingReminderSettingsModel,
    ): Boolean {
        val now = clock.now()
        val delay = now - Instant.fromEpochMilliseconds(getTriggerAt(date, settings))
        return !delay.isNegative() && (date == getToday(now) || delay <= longestAlarmDelay)
    }

    private suspend fun setNextAlarm(
        settings: ReadingReminderSettingsModel,
        keptDate: LocalDate?,
    ) {
        if (!settings.isEnabled) {
            repository.setNextDate(null)
            alarm.cancel()
            return
        }
        val now = clock.now()
        val today = getToday(now)
        val tomorrow = today.plus(DatePeriod(days = 1))
        // Why: a date further ahead comes from a clock that was wrong when it was kept.
        val earliestDate = keptDate?.takeIf { date -> date in today..tomorrow } ?: today
        val nextDate = if (getTriggerAt(earliestDate, settings) > now.toEpochMilliseconds()) earliestDate else tomorrow
        repository.setNextDate(nextDate)
        alarm.set(getTriggerAt(nextDate, settings))
    }

    private fun getToday(now: Instant): LocalDate = now.toLocalDateTime(timeZoneProvider.getTimeZone()).date

    private fun getTriggerAt(
        date: LocalDate,
        settings: ReadingReminderSettingsModel,
    ): Long = date.atTime(settings.time).toTimestampIn(timeZoneProvider.getTimeZone())
}
