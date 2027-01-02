package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderRepositoryImpl
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.SnoozedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.SetReadingReminderEnabledUseCase
import com.quare.bibleplanner.core.readingreminder.fake.passage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/*
 * The scheduler runs over the real repository. "Today" is December 10, 2026, it is 06:00 and the reminder is on at
 * 07:00 unless the test says otherwise.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class PlannedReadingReminderSchedulerTest {
    private val saoPaulo = TimeZoneContext.System.get("America/Sao_Paulo")
    private val auckland = TimeZoneContext.System.get("Pacific/Auckland")
    private val yesterday = december(9)
    private val today = december(10)
    private val tomorrow = december(11)
    private val dayAfterTomorrow = december(12)
    private val morning = LocalTime(
        hour = 7,
        minute = 0,
    )
    private val evening = LocalTime(
        hour = 20,
        minute = 30,
    )

    // Emits every list it is given, also one equal to the last, as the plan does when a verse is marked.
    private val unreadReminders = MutableSharedFlow<List<PlannedReadingReminderModel>>(replay = 1)
    private val language = MutableStateFlow(Language.ENGLISH)
    private val notifications = FakePlannedReadingNotifications()
    private val isNotificationAllowed = MutableStateFlow(true)
    private val appForeground = AppForegroundStateHolder()
    private lateinit var now: Instant
    private lateinit var repository: ReadingReminderRepositoryImpl
    private lateinit var scheduler: PlannedReadingReminderScheduler
    private lateinit var setEnabled: SetReadingReminderEnabledUseCase

    @Test
    fun `GIVEN the hour of today still ahead WHEN the app opens THEN plans today and the days after`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))

        // When
        openApp()

        // Then
        assertEquals(
            listOf(planOf(today, tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the hour of today already past WHEN the app opens THEN plans only the days after`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            hour = 8,
        )

        // When
        openApp()

        // Then
        assertEquals(
            listOf(planOf(tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the exact hour of the reminder WHEN the app opens THEN today is no longer ahead`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            hour = 7,
        )

        // When
        openApp()

        // Then
        assertEquals(
            listOf(planOf(tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN unread days of past dates WHEN the app opens THEN never plans them`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(december(1), yesterday, today))

        // When
        openApp()

        // Then
        assertEquals(
            listOf(planOf(today)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN unread days beyond 60 days WHEN the app opens THEN plans up to the sixtieth day after today`() =
        runTest {
            // Given
            val allDates = (0..100).map { days -> today.plus(DatePeriod(days = days)) }
            prepareScenario(unreadDates = allDates)

            // When
            openApp()

            // Then
            assertEquals(
                (0..60).map { days -> today.plus(DatePeriod(days = days)) },
                notifications.plans.single().dates,
            )
        }

    // At 08:00 of the 10th in Auckland it is still the 9th in UTC and in the Americas.
    @Test
    fun `GIVEN a phone in Auckland past the hour WHEN the app opens THEN goes by the time there`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            hour = 8,
            timeZone = auckland,
        )

        // When
        openApp()

        // Then
        assertEquals(
            listOf(planOf(tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN another time and language chosen WHEN the app opens THEN plans with both`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            hour = 8,
        )
        repository.setTime(evening)
        language.value = Language.PORTUGUESE_BRAZIL

        // When
        openApp()

        // Then
        assertEquals(
            listOf(
                planOf(
                    today,
                    tomorrow,
                    time = evening,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            ),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the app open WHEN a day is marked as read THEN it drops out of the plan`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        openApp()

        // When
        changeUnreadDates(tomorrow)

        // Then
        assertEquals(
            listOf(planOf(today, tomorrow), planOf(tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the app open and a day read WHEN it is unmarked THEN it comes back to the plan`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(tomorrow))
        openApp()

        // When
        changeUnreadDates(today, tomorrow)

        // Then
        assertEquals(
            listOf(planOf(tomorrow), planOf(today, tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the app open WHEN another time is chosen THEN plans every day again at that time`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        openApp()

        // When
        repository.setTime(evening)
        runCurrent()

        // Then
        assertEquals(
            planOf(
                today,
                tomorrow,
                time = evening,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the app open WHEN its language changes THEN plans every day again in that language`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        openApp()

        // When
        language.value = Language.SPANISH
        runCurrent()

        // Then
        assertEquals(
            planOf(
                today,
                tomorrow,
                language = Language.SPANISH,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the app open WHEN the same dates get the reading of another plan THEN plans the new reading`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today))
            openApp()
            val booksPlanReminder = plannedReminder(
                date = today,
                readingPlanType = ReadingPlanType.BOOKS,
            )

            // When
            unreadReminders.emit(listOf(booksPlanReminder))
            runCurrent()

            // Then
            assertEquals(listOf(booksPlanReminder), notifications.plans.last().reminders)
        }

    @Test
    fun `GIVEN the app open WHEN a verse mark leaves every unread day the same THEN plans nothing again`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        openApp()

        // When
        changeUnreadDates(today, tomorrow)

        // Then
        assertEquals(
            listOf(planOf(today, tomorrow)),
            notifications.plans,
        )
    }

    // The notification names every passage of the day, read or not, so it still says the same.
    @Test
    fun `GIVEN the app open WHEN one of the two passages of a day is read THEN plans nothing again`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today))
        openApp()

        // When
        unreadReminders.emit(
            listOf(
                plannedReminder(
                    date = today,
                    isFirstPassageRead = true,
                ),
            ),
        )
        runCurrent()

        // Then
        assertEquals(1, notifications.plans.size)
    }

    @Test
    fun `GIVEN the app open WHEN only what a day says changes THEN plans it again`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today))
        openApp()
        val catchUp = plannedReminder(
            date = today,
            message = ReadingReminderMessage.CatchUp,
        )

        // When
        unreadReminders.emit(listOf(catchUp))
        runCurrent()

        // Then
        assertEquals(listOf(catchUp), notifications.plans.last().reminders)
    }

    @Test
    fun `GIVEN the reminder off WHEN the app opens THEN removes what was planned without following the plan`() =
        runTest {
            // Given
            prepareScenario(
                unreadDates = listOf(today, tomorrow),
                isEnabled = false,
            )

            // When
            openApp()

            // Then
            assertEquals(
                listOf(planOf()),
                notifications.plans,
            )
            assertEquals(0, unreadReminders.subscriptionCount.value)
        }

    @Test
    fun `GIVEN the app open WHEN the reminder is turned off THEN removes what was planned and leaves the plan`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow))
            openApp()

            // When
            repository.setEnabled(false)
            runCurrent()

            // Then
            assertEquals(planOf(), notifications.plans.last())
            assertEquals(0, unreadReminders.subscriptionCount.value)
        }

    @Test
    fun `GIVEN the app open with the reminder off WHEN it is turned on THEN plans the unread days`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            isEnabled = false,
        )
        openApp()

        // When
        repository.setEnabled(true)
        runCurrent()

        // Then
        assertEquals(planOf(today, tomorrow), notifications.plans.last())
    }

    @Test
    fun `GIVEN shown notifications WHEN one of their days is read THEN dismisses only the one of that day`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(yesterday, today, tomorrow))
        notifications.shownDates = setOf(yesterday, today)
        openApp()

        // When
        changeUnreadDates(yesterday, tomorrow)

        // Then
        assertEquals(setOf(yesterday), notifications.shownDates)
    }

    @Test
    fun `GIVEN shown notifications WHEN the reminder is turned off THEN leaves them where they are`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        notifications.shownDates = setOf(today)
        openApp()

        // When
        repository.setEnabled(false)
        runCurrent()

        // Then
        assertEquals(setOf(today), notifications.shownDates)
    }

    @Test
    fun `GIVEN no app open WHEN planning again THEN plans once and dismisses the day read`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(tomorrow, dayAfterTomorrow))
        notifications.shownDates = setOf(today)

        // When
        scheduler.planAgain()

        // Then
        assertEquals(
            listOf(planOf(tomorrow, dayAfterTomorrow)),
            notifications.plans,
        )
        assertEquals(emptySet(), notifications.shownDates)
        assertEquals(0, unreadReminders.subscriptionCount.value)
    }

    @Test
    fun `GIVEN a day read while another plan is being made WHEN planning again THEN goes by the newer reading`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow))
            val gate = CompletableDeferred<Unit>()
            notifications.gate = gate
            launch { scheduler.planAgain() }
            runCurrent()

            // When
            launch { scheduler.planAgain() }
            runCurrent()
            changeUnreadDates(tomorrow)
            gate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(planOf(tomorrow), notifications.plans.last())
        }

    @Test
    fun `GIVEN the app open behind a newer plan WHEN its turn comes THEN never plans the older reading`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        openApp()
        moveClockTo(
            hour = 6,
            minute = 0,
            date = tomorrow,
        )
        val gate = CompletableDeferred<Unit>()
        notifications.gate = gate
        launch { scheduler.planAgain() }
        runCurrent()
        launch { scheduler.planAgain() }
        runCurrent()

        // When
        changeUnreadDates(tomorrow, dayAfterTomorrow)
        changeUnreadDates(dayAfterTomorrow)
        gate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(planOf(dayAfterTomorrow), notifications.plans.last())
        assertEquals(1, notifications.plans.count { plan -> plan == planOf(tomorrow, dayAfterTomorrow) })
    }

    @Test
    fun `GIVEN no app open WHEN the settings change THEN plans once with them and returns`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))

        // When
        scheduler.changeSettings { repository.setTime(evening) }

        // Then
        assertEquals(
            listOf(
                planOf(
                    today,
                    tomorrow,
                    time = evening,
                ),
            ),
            notifications.plans,
        )
        assertEquals(0, unreadReminders.subscriptionCount.value)
    }

    @Test
    fun `GIVEN a time still being saved WHEN waiting for the changes THEN returns once its days are planned`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today))
            backgroundScope.launch {
                scheduler.changeSettings {
                    delay(1.seconds)
                    repository.setTime(evening)
                }
            }
            runCurrent()

            // When
            scheduler.awaitChanges()

            // Then
            assertEquals(
                listOf(
                    planOf(
                        today,
                        time = evening,
                    ),
                ),
                notifications.plans,
            )
        }

    @Test
    fun `GIVEN no app open WHEN the reminder is turned off THEN removes what was planned`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))

        // When
        scheduler.changeSettings { repository.setEnabled(false) }

        // Then
        assertEquals(
            listOf(planOf()),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN a plan that failed with the app open WHEN the reading changes THEN plans the change`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        notifications.planningError = IllegalStateException("no permission")
        openApp()
        notifications.planningError = null

        // When
        changeUnreadDates(tomorrow)

        // Then
        assertEquals(
            listOf(planOf(tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN a plan that failed with the app open WHEN coming back to the app THEN plans it again`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        notifications.planningError = IllegalStateException("no permission")
        openApp()
        notifications.planningError = null

        // When
        returnToApp()

        // Then
        assertEquals(
            listOf(planOf(today, tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the app suspended for a day WHEN coming back to it THEN moves the days planned ahead`() = runTest {
        // Given
        val lastDate = today.plus(DatePeriod(days = 60))
        val nextDate = today.plus(DatePeriod(days = 61))
        prepareScenario(unreadDates = listOf(lastDate, nextDate))
        openApp()
        now = now.plus(1.days)

        // When
        returnToApp()

        // Then
        assertEquals(
            listOf(planOf(lastDate), planOf(lastDate, nextDate)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN nothing changed WHEN coming back to the app the same day THEN plans nothing again`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        openApp()

        // When
        returnToApp()

        // Then
        assertEquals(
            listOf(planOf(today, tomorrow)),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN the app open WHEN the settings change THEN plans the change only once`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today))
        openApp()

        // When
        scheduler.changeSettings { repository.setTime(evening) }
        runCurrent()

        // Then
        assertEquals(
            listOf(
                planOf(today),
                planOf(
                    today,
                    time = evening,
                ),
            ),
            notifications.plans,
        )
    }

    @Test
    fun `GIVEN notifications that can not be planned WHEN planning again THEN does not throw`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today))
        notifications.planningError = IllegalStateException("no permission")

        // When
        val result = runCatching { scheduler.planAgain() }

        // Then
        assertEquals(Result.success(Unit), result)
    }

    @Test
    fun `GIVEN the reminder of today already shown WHEN moving it later today THEN plans from tomorrow`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        openApp()
        now = now.plus(2.hours)

        // When
        repository.setTime(evening)
        runCurrent()

        // Then
        assertEquals(
            planOf(
                tomorrow,
                time = evening,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the app opened after the reminder was shown WHEN moving it later today THEN plans from tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                unreadDates = listOf(today, tomorrow),
                hour = 8,
            )
            openApp()

            // When
            repository.setTime(evening)
            runCurrent()

            // Then
            assertEquals(
                planOf(
                    tomorrow,
                    time = evening,
                ),
                notifications.plans.last(),
            )
        }

    @Test
    fun `GIVEN a reminder turned on after its hour WHEN moving it later today THEN plans today`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            hour = 8,
            isEnabled = false,
        )
        openApp()
        repository.setEnabled(true)
        runCurrent()

        // When
        repository.setTime(evening)
        runCurrent()

        // Then
        assertEquals(
            planOf(
                today,
                tomorrow,
                time = evening,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the app open with notifications off WHEN they are allowed again THEN plans the unread days`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow))
        isNotificationAllowed.value = false
        openApp()

        // When
        isNotificationAllowed.value = true
        runCurrent()

        // Then
        assertEquals(planOf(today, tomorrow), notifications.plans.last())
    }

    @Test
    fun `GIVEN the app open WHEN putting the reminder off THEN it comes back in an hour and the other days stay`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
            openApp()
            moveClockTo(
                hour = 7,
                minute = 10,
            )

            // When
            scheduler.snooze(plannedReminder(today).reminder.location)

            // Then
            assertEquals(
                planOf(
                    tomorrow,
                    dayAfterTomorrow,
                    snoozed = snoozedToday(
                        hour = 8,
                        minute = 10,
                    ),
                ),
                notifications.plans.last(),
            )
        }

    @Test
    fun `GIVEN no app open WHEN putting the reminder of today off THEN plans once with it and returns`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        moveClockTo(
            hour = 7,
            minute = 10,
        )

        // When
        scheduler.snooze(plannedReminder(today).reminder.location)

        // Then
        assertEquals(
            listOf(
                planOf(
                    tomorrow,
                    dayAfterTomorrow,
                    snoozed = snoozedToday(
                        hour = 8,
                        minute = 10,
                    ),
                ),
            ),
            notifications.plans,
        )
        assertEquals(0, unreadReminders.subscriptionCount.value)
    }

    @Test
    fun `GIVEN a trip west back before the hour WHEN putting the reminder of today off THEN today has only that one`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow))
            openApp()
            moveClockTo(
                hour = 5,
                minute = 10,
            )

            // When
            scheduler.snooze(plannedReminder(today).reminder.location)

            // Then
            assertEquals(
                planOf(
                    tomorrow,
                    snoozed = snoozedToday(
                        hour = 6,
                        minute = 10,
                    ),
                ),
                notifications.plans.last(),
            )
        }

    @Test
    fun `GIVEN a reminder put off WHEN another day is read THEN it is still there`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        openApp()
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(plannedReminder(today).reminder.location)

        // When
        changeUnreadDates(today, dayAfterTomorrow)

        // Then
        assertEquals(
            planOf(
                dayAfterTomorrow,
                snoozed = snoozedToday(
                    hour = 8,
                    minute = 10,
                ),
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN a reminder put off with the app closed WHEN the app opens THEN it is still there`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(plannedReminder(today).reminder.location)
        scheduler = createScheduler(saoPaulo)
        moveClockTo(
            hour = 7,
            minute = 30,
        )

        // When
        openApp()

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
                snoozed = snoozedToday(
                    hour = 8,
                    minute = 10,
                ),
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN its day is read THEN drops it`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        openApp()
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(plannedReminder(today).reminder.location)

        // When
        changeUnreadDates(tomorrow, dayAfterTomorrow)

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN a reminder put off whose hour passed WHEN planning again THEN drops it`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        openApp()
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(plannedReminder(today).reminder.location)
        moveClockTo(
            hour = 8,
            minute = 10,
        )

        // When
        changeUnreadDates(today, dayAfterTomorrow)

        // Then
        assertEquals(
            planOf(dayAfterTomorrow),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN coming back to the app the next day THEN drops it and plans that day`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
            openApp()
            moveClockTo(
                hour = 7,
                minute = 10,
            )
            scheduler.snooze(plannedReminder(today).reminder.location)
            moveClockTo(
                date = tomorrow,
                hour = 6,
                minute = 0,
            )

            // When
            returnToApp()

            // Then
            assertEquals(
                planOf(
                    tomorrow,
                    dayAfterTomorrow,
                ),
                notifications.plans.last(),
            )
        }

    @Test
    fun `GIVEN a reminder that came back WHEN putting it off again THEN waits another hour`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        openApp()
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(plannedReminder(today).reminder.location)
        moveClockTo(
            hour = 8,
            minute = 15,
        )

        // When
        scheduler.snooze(plannedReminder(today).reminder.location)

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
                snoozed = snoozedToday(
                    hour = 9,
                    minute = 15,
                ),
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN less than an hour left today WHEN putting the reminder off THEN it comes back before midnight`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
            moveClockTo(
                hour = 23,
                minute = 10,
            )

            // When
            scheduler.snooze(plannedReminder(today).reminder.location)

            // Then
            assertEquals(
                planOf(
                    tomorrow,
                    dayAfterTomorrow,
                    snoozed = snoozedToday(
                        hour = 23,
                        minute = 45,
                    ),
                ),
                notifications.plans.last(),
            )
        }

    @Test
    fun `GIVEN the last minutes of the day WHEN putting the reminder off THEN nothing comes back`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        moveClockTo(
            hour = 23,
            minute = 45,
        )

        // When
        scheduler.snooze(plannedReminder(today).reminder.location)

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the day already read WHEN putting its reminder off THEN nothing comes back`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(tomorrow, dayAfterTomorrow))
        moveClockTo(
            hour = 7,
            minute = 10,
        )

        // When
        scheduler.snooze(plannedReminder(today).reminder.location)

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the notification of yesterday WHEN putting it off THEN nothing comes back`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(yesterday, today, tomorrow, dayAfterTomorrow))
        moveClockTo(
            hour = 7,
            minute = 10,
        )

        // When
        scheduler.snooze(plannedReminder(yesterday).reminder.location)

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN the notification of another plan WHEN putting it off THEN nothing comes back`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        val booksPlanReminder = plannedReminder(
            date = today,
            readingPlanType = ReadingPlanType.BOOKS,
        )

        // When
        scheduler.snooze(booksPlanReminder.reminder.location)

        // Then
        assertEquals(
            planOf(
                tomorrow,
                dayAfterTomorrow,
            ),
            notifications.plans.last(),
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN turning the reminder off THEN nothing is planned`() = runTest {
        // Given
        prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
        openApp()
        moveClockTo(
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(plannedReminder(today).reminder.location)

        // When
        setEnabled(false)
        runCurrent()

        // Then
        assertEquals(planOf(), notifications.plans.last())
    }

    @Test
    fun `GIVEN a reminder put off and turned off WHEN turning it on within the hour THEN it does not come back`() =
        runTest {
            // Given
            prepareScenario(unreadDates = listOf(today, tomorrow, dayAfterTomorrow))
            openApp()
            moveClockTo(
                hour = 7,
                minute = 10,
            )
            scheduler.snooze(plannedReminder(today).reminder.location)
            setEnabled(false)
            runCurrent()
            moveClockTo(
                hour = 7,
                minute = 20,
            )

            // When
            setEnabled(true)
            runCurrent()

            // Then
            assertEquals(
                planOf(
                    tomorrow,
                    dayAfterTomorrow,
                ),
                notifications.plans.last(),
            )
        }

    @Test
    fun `GIVEN the reminder off WHEN putting off the notification still there THEN nothing is planned`() = runTest {
        // Given
        prepareScenario(
            unreadDates = listOf(today, tomorrow),
            isEnabled = false,
        )
        moveClockTo(
            hour = 7,
            minute = 10,
        )

        // When
        scheduler.snooze(plannedReminder(today).reminder.location)

        // Then
        assertEquals(planOf(), notifications.plans.last())
    }

    private fun TestScope.openApp() {
        backgroundScope.launch { scheduler.onAppOpen() }
        runCurrent()
    }

    private fun TestScope.returnToApp() {
        appForeground.onForegrounded()
        runCurrent()
    }

    private suspend fun TestScope.changeUnreadDates(vararg dates: LocalDate) {
        unreadReminders.emit(dates.map(::plannedReminder))
        runCurrent()
    }

    private fun december(day: Int): LocalDate = LocalDate(
        year = 2026,
        month = 12,
        day = day,
    )

    private fun moveClockTo(
        hour: Int,
        minute: Int,
        date: LocalDate = today,
    ) {
        now = LocalDateTime(
            date = date,
            time = LocalTime(
                hour = hour,
                minute = minute,
            ),
        ).toInstant(
            timeZone = saoPaulo,
            onTransition = TransitionHandler.USE_OFFSET_BEFORE,
        )
    }

    private fun snoozedToday(
        hour: Int,
        minute: Int,
    ): SnoozedReadingReminderModel = SnoozedReadingReminderModel(
        until = LocalDateTime(
            date = today,
            time = LocalTime(
                hour = hour,
                minute = minute,
            ),
        ),
        reminder = plannedReminder(today).reminder,
    )

    private fun planOf(
        vararg dates: LocalDate,
        time: LocalTime = morning,
        language: Language = Language.ENGLISH,
        snoozed: SnoozedReadingReminderModel? = null,
    ): FakePlannedReadingNotifications.Plan = FakePlannedReadingNotifications.Plan(
        reminders = dates.map(::plannedReminder),
        snoozed = snoozed,
        time = time,
        language = language,
    )

    private fun plannedReminder(
        date: LocalDate,
        readingPlanType: ReadingPlanType = ReadingPlanType.CHRONOLOGICAL,
        isFirstPassageRead: Boolean = false,
        message: ReadingReminderMessage = ReadingReminderMessage.Today,
    ): PlannedReadingReminderModel = PlannedReadingReminderModel(
        date = date,
        reminder = ReadingReminderModel(
            location = PlanDayLocationModel(
                weekNumber = 1,
                dayNumber = date.day,
                readingPlanType = readingPlanType,
            ),
            passages = listOf(
                passage(
                    bookId = BookId.GEN,
                    chapterNumbers = listOf(1),
                    isRead = isFirstPassageRead,
                ),
                passage(
                    bookId = BookId.EXO,
                    chapterNumbers = listOf(1),
                ),
            ),
            dayIndex = 1,
            totalDays = 364,
            message = message,
        ),
    )

    private fun createScheduler(timeZone: TimeZone): PlannedReadingReminderScheduler = PlannedReadingReminderScheduler(
        repository = repository,
        observeActiveReadingReminder = {
            combine(repository.observeSettings(), isNotificationAllowed) { settings, isAllowed ->
                settings.copy(isEnabled = settings.isEnabled && isAllowed)
            }
        },
        observeUnreadReadingReminders = { unreadReminders },
        getAppLanguageFlow = { language },
        notifications = notifications,
        appForegroundStateHolder = appForeground,
        timeZoneProvider = { timeZone },
        clock = object : Clock {
            override fun now(): Instant = this@PlannedReadingReminderSchedulerTest.now
        },
    )

    private suspend fun prepareScenario(
        unreadDates: List<LocalDate>,
        hour: Int = 6,
        timeZone: TimeZone = saoPaulo,
        isEnabled: Boolean = true,
    ) {
        now = LocalDateTime(
            date = today,
            time = LocalTime(
                hour = hour,
                minute = 0,
            ),
        ).toInstant(
            timeZone = timeZone,
            onTransition = TransitionHandler.USE_OFFSET_BEFORE,
        )
        repository = ReadingReminderRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))
        repository.setEnabled(isEnabled)
        unreadReminders.emit(unreadDates.map(::plannedReminder))
        scheduler = createScheduler(timeZone)
        setEnabled = SetReadingReminderEnabledUseCase(
            repository = repository,
            scheduler = scheduler,
        )
    }
}

// Keeps what is planned each time, and what is on the screen of the phone.
private class FakePlannedReadingNotifications : PlannedReadingNotifications {
    val plans = mutableListOf<Plan>()
    var shownDates = emptySet<LocalDate>()
    var planningError: Exception? = null
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun replacePlanned(
        reminders: List<PlannedReadingReminderModel>,
        snoozed: SnoozedReadingReminderModel?,
        time: LocalTime,
        language: Language,
    ) {
        planningError?.let { error -> throw error }
        gate?.await()
        plans += Plan(
            reminders = reminders,
            snoozed = snoozed,
            time = time,
            language = language,
        )
    }

    override suspend fun dismissShownExcept(dates: Set<LocalDate>) {
        shownDates = shownDates intersect dates
    }

    data class Plan(
        val reminders: List<PlannedReadingReminderModel>,
        val snoozed: SnoozedReadingReminderModel?,
        val time: LocalTime,
        val language: Language,
    ) {
        val dates: List<LocalDate>
            get() = reminders.map { reminder -> reminder.date }
    }
}
