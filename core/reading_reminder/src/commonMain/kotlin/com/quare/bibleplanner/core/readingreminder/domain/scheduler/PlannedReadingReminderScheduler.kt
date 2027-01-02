package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.date.TimeZoneProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.model.SnoozedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveActiveReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveUnreadReadingReminders
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/*
 * Why: the reminder on a platform that shows a notification at its hour without waking the app (iOS, macOS, Windows), so
 * the rule can't be asked then. The days still unread are planned ahead instead, one notification each, and planned again
 * whenever what they were made from changes: the read marks, the plan, its start date, the settings or the language.
 * On this device those only change while the app runs, or in the button of the notification, which plans again by
 * itself; a day read on another device keeps its notification until the app opens and syncs.
 */
class PlannedReadingReminderScheduler(
    private val repository: ReadingReminderRepository,
    private val observeActiveReadingReminder: ObserveActiveReadingReminder,
    private val observeUnreadReadingReminders: ObserveUnreadReadingReminders,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val notifications: PlannedReadingNotifications,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val timeZoneProvider: TimeZoneProvider,
    private val clock: Clock,
) : ReadingReminderScheduler {
    private val mutex = Mutex()
    private val changesMutex = Mutex()
    private val fetchCount = MutableStateFlow(0)
    private var appliedSchedule: Schedule? = null
    private var appliedSettings: ReadingReminderSettingsModel? = null

    override suspend fun changeSettings(change: suspend () -> Unit) {
        changesMutex.withLock {
            change()
            planAgain()
        }
    }

    // Why: a Mac app quits as its window closes, which is when a time just typed is saved.
    suspend fun awaitChanges() {
        changesMutex.withLock { }
    }

    /*
     * Why: it goes on for as long as the app runs, which is when the reading changes. Coming back to the app counts as
     * opening it: iOS keeps it suspended for days, and the days planned ahead have to move along with the date.
     */
    override suspend fun onAppOpen() {
        combine(
            observePlans(),
            appForegroundStateHolder.isForeground,
        ) { plan, _ -> plan to fetchCount.value }
            .conflate()
            .collect { (plan, fetchCountThen) ->
                mutex.withLock {
                    // Why: one planned again while this waited was made from a newer reading, which this would undo.
                    val isStale = fetchCount.value != fetchCountThen
                    (if (isStale) observePlans().first() else plan).scheduleLocked()
                }
            }
    }

    override suspend fun snooze(location: PlanDayLocationModel) {
        changesMutex.withLock {
            // Why: read and planned in one go, or a day read in between would be planned from before it was.
            mutex.withLock {
                val plan = fetchNewestPlan()
                val now = getLocalNow()
                if (plan.findReminder(now.date)?.location == location) {
                    // Why: today's was shown, whatever the hour says after a trip west.
                    repository.setSettledDate(now.date)
                    now.getSnoozeEndOrNull()?.let { end -> repository.setSnoozedUntil(end) }
                    // Why: the settled date isn't part of what is compared, and it may be all that changed.
                    appliedSchedule = null
                }
                plan.scheduleLocked()
            }
        }
    }

    suspend fun planAgain() {
        // Why: read and planned in one go, or a plan made meanwhile from a newer reading would be undone by this one.
        mutex.withLock { fetchNewestPlan().scheduleLocked() }
    }

    /*
     * Why: iOS drops what is planned while notifications are off, so a permission that comes back plans again. With the
     * reminder off the plan isn't followed, since every mark scores its days against the whole Bible.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlans(): Flow<Plan> = observeActiveReadingReminder().flatMapLatest { settings ->
        if (settings.isEnabled) {
            combine(
                observeUnreadReadingReminders(),
                getAppLanguageFlow(),
            ) { unreadReminders, language ->
                Plan(
                    settings = settings,
                    unreadReminders = unreadReminders,
                    language = language,
                )
            }
        } else {
            getAppLanguageFlow().map { language ->
                Plan(
                    settings = settings,
                    unreadReminders = emptyList(),
                    language = language,
                )
            }
        }
    }

    private suspend fun fetchNewestPlan(): Plan = observePlans().first().also { fetchCount.value++ }

    private fun Plan.findReminder(date: LocalDate): ReadingReminderModel? =
        unreadReminders.find { planned -> planned.date == date }?.reminder

    private fun Plan.withReadMarksCleared(): Plan = copy(
        unreadReminders = unreadReminders.map { planned ->
            planned.copy(
                reminder = planned.reminder.copy(
                    passages = planned.reminder.passages.map { passage -> passage.copy(isRead = false) },
                ),
            )
        },
    )

    /*
     * Why: what is already planned isn't planned again: one more passage marked in a day still unread changes nothing
     * any notification says, and a setting changed with the app open gets here twice. The first reading of a date and a
     * whole day read do change what the days after them say. A plan that failed isn't kept, so the next return to the
     * app tries it again. Only with the mutex held.
     */
    private suspend fun Plan.scheduleLocked() {
        val snoozedUntil = repository.getSnoozedUntil()
        val now = getLocalNow()
        val schedule = Schedule(
            plan = withReadMarksCleared(),
            today = now.date,
            snoozedUntil = snoozedUntil,
        )
        if (schedule == appliedSchedule) return
        appliedSchedule = null
        suspendRunCatching {
            settleToday(settings)
            val settledDate = repository.getSettledDate()
            notifications.replacePlanned(
                reminders = unreadReminders.filter { reminder ->
                    reminder.date != settledDate && isUpcoming(reminder, settings)
                },
                snoozed = snoozedUntil
                    ?.takeIf { end -> end > now && end.date == now.date }
                    ?.let { end ->
                        findReminder(end.date)?.let { reminder ->
                            SnoozedReadingReminderModel(
                                until = end,
                                reminder = reminder,
                            )
                        }
                    },
                time = settings.time,
                language = language,
            )
            if (settings.isEnabled) {
                notifications.dismissShownExcept(unreadReminders.map { reminder -> reminder.date }.toSet())
            }
            appliedSchedule = schedule
        }.onFailure { error -> Logger.e(error) { "Failed to plan the reading reminders" } }
    }

    /*
     * Why: no system tells the app that a notification was shown, so it is worked out from the hour that was planned:
     * once it goes by, today had its reminder, and moving the time to later today must not bring a second one.
     */
    private suspend fun settleToday(settings: ReadingReminderSettingsModel) {
        val now = getLocalNow()
        val plannedSettings = appliedSettings ?: settings
        val plannedAt = now.date.atTime(plannedSettings.time)
        val changedAt = repository.getChangedAt()
        val isPlannedAhead = changedAt == null || plannedAt > changedAt
        if (plannedSettings.isEnabled && isPlannedAhead && plannedAt <= now) repository.setSettledDate(now.date)
        if (plannedSettings != settings) repository.setChangedAt(now)
        appliedSettings = settings
    }

    private fun isUpcoming(
        reminder: PlannedReadingReminderModel,
        settings: ReadingReminderSettingsModel,
    ): Boolean {
        val now = getLocalNow()
        return reminder.date.atTime(settings.time) > now &&
            reminder.date <= now.date.plus(DatePeriod(days = DAYS_AHEAD))
    }

    private fun getLocalNow(): LocalDateTime = clock.now().toLocalDateTime(timeZoneProvider.getTimeZone())

    private data class Plan(
        val settings: ReadingReminderSettingsModel,
        val unreadReminders: List<PlannedReadingReminderModel>,
        val language: Language,
    )

    private data class Schedule(
        val plan: Plan,
        val today: LocalDate,
        val snoozedUntil: LocalDateTime?,
    )

    private companion object {
        // Why: iOS keeps 64 pending notifications of an app, all kinds together, and drops the ones beyond.
        const val DAYS_AHEAD = 60
    }
}
