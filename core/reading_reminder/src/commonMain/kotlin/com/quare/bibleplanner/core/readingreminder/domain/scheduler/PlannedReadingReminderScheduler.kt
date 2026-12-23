package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.date.TimeZoneProvider
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveUnreadReadingReminders
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/*
 * Why: the reminder on a platform that shows a notification at its hour without waking the app (iOS), so the rule
 * can't be asked then. The days still unread are planned ahead instead, one notification each, and planned again
 * whenever what they were made from changes: the read marks, the plan, its start date, the settings or the language.
 * All of those only change while the app runs, or in the button of the notification, which plans again by itself.
 */
class PlannedReadingReminderScheduler(
    private val repository: ReadingReminderRepository,
    private val observeUnreadReadingReminders: ObserveUnreadReadingReminders,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val notifications: PlannedReadingNotifications,
    private val timeZoneProvider: TimeZoneProvider,
    private val clock: Clock,
) : ReadingReminderScheduler {
    private val mutex = Mutex()

    override suspend fun onSettingsChange() {
        planAgain()
    }

    /*
     * Why: it goes on for as long as the app runs, which is when the reading changes. A passage marked in a day still
     * unread changes nothing its notification says, so it plans nothing again.
     */
    override suspend fun onAppOpen() {
        observePlans()
            .distinctUntilChangedBy { plan ->
                plan.withReadMarksCleared()
            }.conflate()
            .collect { plan -> plan.apply() }
    }

    suspend fun planAgain() {
        observePlans().first().apply()
    }

    // Why: with the reminder off the plan isn't followed, since every mark scores its days against the whole Bible.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlans(): Flow<Plan> = repository.observeSettings().flatMapLatest { settings ->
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

    private fun Plan.withReadMarksCleared(): Plan = copy(
        unreadReminders = unreadReminders.map { planned ->
            planned.copy(
                reminder = planned.reminder.copy(
                    passages = planned.reminder.passages.map { passage -> passage.copy(isRead = false) },
                ),
            )
        },
    )

    private suspend fun Plan.apply() {
        mutex.withLock {
            suspendRunCatching {
                notifications.replacePlanned(
                    reminders = unreadReminders.filter { reminder -> isUpcoming(reminder, settings) },
                    time = settings.time,
                    language = language,
                )
                if (settings.isEnabled) {
                    notifications.dismissShownExcept(unreadReminders.map { reminder -> reminder.date }.toSet())
                }
            }.onFailure { error -> Logger.e(error) { "Failed to plan the reading reminders" } }
        }
    }

    private fun isUpcoming(
        reminder: PlannedReadingReminderModel,
        settings: ReadingReminderSettingsModel,
    ): Boolean {
        val now = clock.now().toLocalDateTime(timeZoneProvider.getTimeZone())
        return reminder.date.atTime(settings.time) > now &&
            reminder.date <= now.date.plus(DatePeriod(days = DAYS_AHEAD))
    }

    private data class Plan(
        val settings: ReadingReminderSettingsModel,
        val unreadReminders: List<PlannedReadingReminderModel>,
        val language: Language,
    )

    private companion object {
        // Why: iOS keeps 64 pending notifications of an app, all kinds together, and drops the ones beyond.
        const val DAYS_AHEAD = 60
    }
}
