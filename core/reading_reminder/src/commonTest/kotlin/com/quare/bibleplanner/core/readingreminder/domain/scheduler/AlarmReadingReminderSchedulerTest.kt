package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderRepositoryImpl
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.GetTodayReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.SetReadingReminderEnabledUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/*
 * The scheduler runs over the real repository, and every test gets to its state the way a phone does: the reminder is
 * turned on, time passes, the phone wakes up. "Today" is December 10, 2026, and the reminder is at 07:00 unless the
 * test says otherwise.
 */
internal class AlarmReadingReminderSchedulerTest {
    private val decisionTime = 1.seconds
    private val saoPaulo = TimeZoneContext.System.get("America/Sao_Paulo")
    private val newYork = TimeZoneContext.System.get("America/New_York")
    private val losAngeles = TimeZoneContext.System.get("America/Los_Angeles")
    private val lisbon = TimeZoneContext.System.get("Europe/Lisbon")
    private val auckland = TimeZoneContext.System.get("Pacific/Auckland")
    private val todayReminder = ReadingReminderModel(
        location = PlanDayLocationModel(
            weekNumber = 2,
            dayNumber = 3,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        ),
        passages = emptyList(),
        dayIndex = 10,
        totalDays = 364,
        message = ReadingReminderMessage.Today,
    )
    private val shownReminders = mutableListOf<ReadingReminderModel>()
    private lateinit var clock: FakeClock
    private lateinit var alarm: FakeReadingReminderAlarm
    private lateinit var repository: ReadingReminderRepositoryImpl
    private lateinit var scheduler: AlarmReadingReminderScheduler
    private lateinit var setEnabled: SetReadingReminderEnabledUseCase

    @Test
    fun `GIVEN an hour still ahead today WHEN turning the reminder on THEN sets the alarm for today`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )

        // When
        turnOn()

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN an hour already past today WHEN turning the reminder on THEN sets the alarm for tomorrow`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 8,
            ),
        )

        // When
        turnOn()

        // Then
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
        assertTrue(shownReminders.isEmpty())
    }

    @Test
    fun `GIVEN the reminder turned on after its hour WHEN the phone restarts that day THEN waits for tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 8,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 9,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN the reminder moved to an hour already past WHEN the phone restarts that day THEN waits for tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
            )
            turnOn()
            moveReminderTo(hour = 5)
            clock.dateTime = december(
                day = 10,
                hour = 6,
                minute = 30,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 11,
                    hour = 5,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN the reminder on WHEN moving it later today THEN sets the alarm again for today`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()

        // When
        moveReminderTo(hour = 20)

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 20,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN the reminder on WHEN turning it off THEN cancels the alarm`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()

        // When
        turnOff()

        // Then
        assertNull(alarm.dateTime)
    }

    @Test
    fun `GIVEN the reminder turned off WHEN the phone wakes up after its hour THEN shows and schedules nothing`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
            )
            turnOn()
            turnOff()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertNull(alarm.dateTime)
        }

    @Test
    fun `GIVEN a reminder never turned on WHEN the app opens THEN sets no alarm`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )

        // When
        scheduler.onAppOpen()

        // Then
        assertNull(alarm.dateTime)
    }

    @Test
    fun `GIVEN an alarm the system dropped WHEN the app opens THEN sets it again`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()
        alarm.cancel()

        // When
        scheduler.onAppOpen()

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN the reminder of today already shown WHEN the app opens THEN keeps the alarm for tomorrow`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )
        scheduler.onWakeUp()

        // When
        scheduler.onAppOpen()

        // Then
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
        assertEquals(listOf(todayReminder), shownReminders)
    }

    @Test
    fun `GIVEN the app opened before a late alarm goes off WHEN the phone wakes up THEN still shows the reminder`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 7,
                minute = 2,
            )
            scheduler.onAppOpen()
            clock.dateTime = december(
                day = 10,
                hour = 7,
                minute = 5,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder), shownReminders)
        }

    @Test
    fun `GIVEN an unread day WHEN the alarm goes off THEN shows its reminder and sets the alarm for tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder), shownReminders)
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN nothing to remind of WHEN the alarm goes off THEN only sets the alarm for tomorrow`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
            getTodayReadingReminder = { null },
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertTrue(shownReminders.isEmpty())
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN an hour still ahead WHEN the phone wakes up THEN keeps the alarm of today and shows nothing`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 5,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 6,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 10,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN the reminder of today already shown WHEN the phone wakes up again THEN does not repeat it`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )
        scheduler.onWakeUp()
        clock.dateTime = december(
            day = 10,
            hour = 12,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a slow decision WHEN two wake ups come together THEN shows a single reminder`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
            getTodayReadingReminder = {
                delay(decisionTime)
                todayReminder
            },
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )

        // When
        List(2) { launch { scheduler.onWakeUp() } }.joinAll()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
    }

    @Test
    fun `GIVEN an hour already past being stored WHEN the phone wakes up meanwhile THEN waits for tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 10,
                ),
            )
            turnOn()
            moveReminderTo(hour = 12)
            clock.dateTime = december(
                day = 10,
                hour = 11,
            )

            // When
            val change = launch {
                scheduler.changeSettings {
                    repository.setTime(
                        LocalTime(
                            hour = 10,
                            minute = 30,
                        ),
                    )
                    delay(decisionTime)
                }
            }
            val wakeUp = launch { scheduler.onWakeUp() }
            joinAll(change, wakeUp)

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 11,
                    hour = 10,
                    minute = 30,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN the reminder of today already shown WHEN moving it later today THEN does not remind again that date`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )
            scheduler.onWakeUp()
            moveReminderTo(hour = 20)
            clock.dateTime = december(
                day = 10,
                hour = 20,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder), shownReminders)
        }

    @Test
    fun `GIVEN a phone off at the hour WHEN it restarts later that day THEN shows the missed reminder`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 18,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a phone off since yesterday WHEN it restarts before the hour THEN waits for the hour of today`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 9,
                    hour = 6,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 6,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 10,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a phone off since yesterday WHEN it restarts after the hour THEN shows the reminder of today`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 9,
                    hour = 6,
                ),
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 9,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder), shownReminders)
        }

    @Test
    fun `GIVEN a phone off at a late hour WHEN it restarts after midnight THEN does not show the missed reminder`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 9,
                    hour = 22,
                ),
            )
            turnOn()
            moveReminderTo(
                hour = 23,
                minute = 30,
            )
            clock.dateTime = december(
                day = 10,
                hour = 0,
                minute = 10,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 10,
                    hour = 23,
                    minute = 30,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a late alarm held past midnight WHEN the hour comes that same date THEN reminds once that date`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 9,
                    hour = 22,
                ),
            )
            turnOn()
            moveReminderTo(
                hour = 23,
                minute = 30,
            )
            clock.dateTime = december(
                day = 10,
                hour = 0,
                minute = 10,
            )
            scheduler.onWakeUp()
            clock.dateTime = december(
                day = 10,
                hour = 23,
                minute = 30,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder), shownReminders)
        }

    @Test
    fun `GIVEN a trip west after the reminder WHEN the hour comes again that date THEN does not repeat it`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
            timeZone = lisbon,
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )
        scheduler.onWakeUp()
        clock.timeZone = saoPaulo
        scheduler.onWakeUp()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a trip west back to the date before WHEN the date shown comes again THEN does not repeat it`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
                timeZone = auckland,
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )
            scheduler.onWakeUp()
            // It is still December 9 in Los Angeles, and its hour of that day is past
            clock.timeZone = losAngeles
            scheduler.onWakeUp()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(1, shownReminders.size)
        }

    @Test
    fun `GIVEN a trip east that jumps over the hour WHEN the time zone changes THEN shows the reminder`() = runTest {
        // Given
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
        )
        turnOn()
        clock.timeZone = lisbon

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN an hour still ahead WHEN the time zone changes THEN sets the alarm for that hour in the new one`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
            )
            turnOn()
            clock.timeZone = newYork

            // When
            scheduler.onWakeUp()

            // Then
            assertTrue(shownReminders.isEmpty())
            assertEquals(
                december(
                    day = 10,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a clock that was years ahead WHEN it is corrected THEN sets the alarm for today`() = runTest {
        // Given
        prepareScenario(
            now = LocalDateTime(
                year = 2030,
                month = 1,
                day = 1,
                hour = 12,
                minute = 0,
            ),
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 6,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertTrue(shownReminders.isEmpty())
        assertEquals(
            december(
                day = 10,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN clocks that go forward overnight WHEN setting the next alarm THEN keeps the chosen hour`() = runTest {
        // Given
        prepareScenario(
            now = LocalDateTime(
                year = 2026,
                month = 3,
                day = 7,
                hour = 8,
                minute = 0,
            ),
            timeZone = newYork,
        )

        // When
        turnOn()

        // Then
        assertEquals(Instant.parse("2026-03-08T11:00:00Z"), alarm.instant)
    }

    @Test
    fun `GIVEN an hour the clocks skip WHEN setting the alarm THEN reminds right after the change`() = runTest {
        // Given
        prepareScenario(
            now = LocalDateTime(
                year = 2026,
                month = 3,
                day = 7,
                hour = 8,
                minute = 0,
            ),
            timeZone = newYork,
        )
        turnOn()

        // When
        moveReminderTo(
            hour = 2,
            minute = 30,
        )

        // Then
        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), alarm.instant)
    }

    @Test
    fun `GIVEN an hour the clocks repeat WHEN it comes the second time THEN does not remind again`() = runTest {
        // Given
        prepareScenario(
            now = LocalDateTime(
                year = 2026,
                month = 10,
                day = 31,
                hour = 12,
                minute = 0,
            ),
            timeZone = newYork,
        )
        turnOn()
        moveReminderTo(
            hour = 1,
            minute = 30,
        )
        clock.instant = Instant.parse("2026-11-01T05:30:00Z")
        scheduler.onWakeUp()
        clock.instant = Instant.parse("2026-11-01T06:30:00Z")

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(Instant.parse("2026-11-02T06:30:00Z"), alarm.instant)
    }

    @Test
    fun `GIVEN a reading that can not be decided WHEN the alarm goes off THEN still sets the alarm for tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
                getTodayReadingReminder = { error("no database") },
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a notification that can not be shown WHEN the alarm goes off THEN still sets the alarm for tomorrow`() =
        runTest {
            // Given
            prepareScenario(
                now = december(
                    day = 10,
                    hour = 6,
                ),
                notifier = { error("no permission") },
            )
            turnOn()
            clock.dateTime = december(
                day = 10,
                hour = 7,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN the reminder of today shown WHEN putting it off THEN sets the alarm for one hour later`() = runTest {
        // Given
        showReminderOfToday()
        clock.dateTime = december(
            day = 10,
            hour = 7,
            minute = 10,
        )

        // When
        scheduler.snooze(todayReminder.location)

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 8,
                minute = 10,
            ),
            alarm.dateTime,
        )
        assertEquals(listOf(todayReminder), shownReminders)
    }

    @Test
    fun `GIVEN a reminder put off WHEN its hour comes THEN shows it again and sets the alarm for tomorrow`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 10,
            hour = 8,
            minute = 10,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder, todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off and shown again WHEN the phone wakes up later THEN does not repeat it`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 10,
            hour = 8,
            minute = 10,
        )
        scheduler.onWakeUp()
        clock.dateTime = december(
            day = 10,
            hour = 12,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder, todayReminder), shownReminders)
    }

    @Test
    fun `GIVEN a reminder put off and shown again WHEN tomorrow comes THEN reminds at the usual hour`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 10,
            hour = 8,
            minute = 10,
        )
        scheduler.onWakeUp()
        clock.dateTime = december(
            day = 11,
            hour = 7,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(3, shownReminders.size)
        assertEquals(
            december(
                day = 12,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN its day is read before the hour comes THEN shows nothing more`() = runTest {
        // Given
        var unreadReminder: ReadingReminderModel? = todayReminder
        showReminderOfToday(getTodayReadingReminder = { unreadReminder })
        putOffAtTenPastSeven()
        unreadReminder = null
        clock.dateTime = december(
            day = 10,
            hour = 8,
            minute = 10,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN the day already read WHEN putting its reminder off THEN keeps the alarm for tomorrow`() = runTest {
        // Given
        var unreadReminder: ReadingReminderModel? = todayReminder
        showReminderOfToday(getTodayReadingReminder = { unreadReminder })
        unreadReminder = null

        // When
        scheduler.snooze(todayReminder.location)

        // Then
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN the notification of another day WHEN putting it off THEN keeps the alarm for tomorrow`() = runTest {
        // Given
        showReminderOfToday()
        val yesterdayLocation = todayReminder.location.copy(dayNumber = 2)

        // When
        scheduler.snooze(yesterdayLocation)

        // Then
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN the notification of another plan WHEN putting it off THEN keeps the alarm for tomorrow`() = runTest {
        // Given
        showReminderOfToday()
        val otherPlanLocation = todayReminder.location.copy(readingPlanType = ReadingPlanType.BOOKS)

        // When
        scheduler.snooze(otherPlanLocation)

        // Then
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN an hour that still fits in the day WHEN putting the reminder off THEN waits the whole hour`() = runTest {
        // Given
        showReminderOfToday()
        clock.dateTime = december(
            day = 10,
            hour = 22,
            minute = 40,
        )

        // When
        scheduler.snooze(todayReminder.location)

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 23,
                minute = 40,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN less than an hour left today WHEN putting the reminder off THEN it comes back before midnight`() =
        runTest {
            // Given
            showReminderOfToday()
            clock.dateTime = december(
                day = 10,
                hour = 23,
                minute = 10,
            )

            // When
            scheduler.snooze(todayReminder.location)

            // Then
            assertEquals(
                december(
                    day = 10,
                    hour = 23,
                    minute = 45,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a reminder put off late at night WHEN its alarm goes off ten minutes late THEN still shows it`() =
        runTest {
            // Given
            showReminderOfToday()
            clock.dateTime = december(
                day = 10,
                hour = 23,
                minute = 10,
            )
            scheduler.snooze(todayReminder.location)
            clock.dateTime = december(
                day = 10,
                hour = 23,
                minute = 55,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder, todayReminder), shownReminders)
        }

    @Test
    fun `GIVEN the last minutes of the day WHEN putting the reminder off THEN keeps the alarm for tomorrow`() =
        runTest {
            // Given
            showReminderOfToday()
            clock.dateTime = december(
                day = 10,
                hour = 23,
                minute = 45,
            )

            // When
            scheduler.snooze(todayReminder.location)

            // Then
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a reminder put off WHEN the phone restarts before its hour THEN sets its alarm again`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        alarm.cancel()
        clock.dateTime = december(
            day = 10,
            hour = 7,
            minute = 40,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 10,
                hour = 8,
                minute = 10,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN the phone restarts after its hour that day THEN shows it`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 10,
            hour = 10,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder, todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN the phone restarts the next day before the hour THEN drops it`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 11,
            hour = 6,
        )

        // When
        scheduler.onWakeUp()

        // Then
        assertEquals(listOf(todayReminder), shownReminders)
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN the phone restarts the next day after the hour THEN reminds only once`() =
        runTest {
            // Given
            showReminderOfToday()
            putOffAtTenPastSeven()
            clock.dateTime = december(
                day = 11,
                hour = 9,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder, todayReminder), shownReminders)
            assertEquals(
                december(
                    day = 12,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN a reminder put off WHEN the app opens before its hour THEN keeps its alarm`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 10,
            hour = 7,
            minute = 30,
        )

        // When
        scheduler.onAppOpen()

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 8,
                minute = 10,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off and shown again WHEN putting it off again THEN waits another hour`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()
        clock.dateTime = december(
            day = 10,
            hour = 8,
            minute = 10,
        )
        scheduler.onWakeUp()
        clock.dateTime = december(
            day = 10,
            hour = 8,
            minute = 15,
        )

        // When
        scheduler.snooze(todayReminder.location)

        // Then
        assertEquals(
            december(
                day = 10,
                hour = 9,
                minute = 15,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off WHEN turning the reminder off THEN cancels the alarm`() = runTest {
        // Given
        showReminderOfToday()
        putOffAtTenPastSeven()

        // When
        turnOff()

        // Then
        assertNull(alarm.dateTime)
    }

    @Test
    fun `GIVEN a reminder put off and turned off WHEN turning it on within the hour THEN waits for tomorrow`() =
        runTest {
            // Given
            showReminderOfToday()
            putOffAtTenPastSeven()
            turnOff()
            clock.dateTime = december(
                day = 10,
                hour = 7,
                minute = 20,
            )

            // When
            turnOn()

            // Then
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    @Test
    fun `GIVEN the reminder turned off WHEN putting off the notification still there THEN nothing comes back`() =
        runTest {
            // Given
            showReminderOfToday()
            turnOff()
            putOffAtTenPastSeven()
            clock.dateTime = december(
                day = 10,
                hour = 8,
                minute = 10,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(listOf(todayReminder), shownReminders)
            assertNull(alarm.dateTime)
        }

    @Test
    fun `GIVEN a notification put off with the reminder off WHEN turning it on THEN waits for tomorrow`() = runTest {
        // Given
        showReminderOfToday()
        turnOff()
        putOffAtTenPastSeven()

        // When
        turnOn()

        // Then
        assertEquals(
            december(
                day = 11,
                hour = 7,
            ),
            alarm.dateTime,
        )
    }

    @Test
    fun `GIVEN a reminder put off that can not be decided WHEN its hour comes THEN sets the alarm for tomorrow`() =
        runTest {
            // Given
            var isDatabaseBroken = false
            showReminderOfToday(
                getTodayReadingReminder = {
                    if (isDatabaseBroken) error("no database")
                    todayReminder
                },
            )
            putOffAtTenPastSeven()
            isDatabaseBroken = true
            clock.dateTime = december(
                day = 10,
                hour = 8,
                minute = 10,
            )

            // When
            scheduler.onWakeUp()

            // Then
            assertEquals(
                december(
                    day = 11,
                    hour = 7,
                ),
                alarm.dateTime,
            )
        }

    // Turns the reminder on at 06:00 of today and lets its alarm go off at 07:00.
    private suspend fun showReminderOfToday(
        getTodayReadingReminder: GetTodayReadingReminder = GetTodayReadingReminder { todayReminder },
    ) {
        prepareScenario(
            now = december(
                day = 10,
                hour = 6,
            ),
            getTodayReadingReminder = getTodayReadingReminder,
        )
        turnOn()
        clock.dateTime = december(
            day = 10,
            hour = 7,
        )
        scheduler.onWakeUp()
    }

    private suspend fun putOffAtTenPastSeven() {
        clock.dateTime = december(
            day = 10,
            hour = 7,
            minute = 10,
        )
        scheduler.snooze(todayReminder.location)
    }

    private suspend fun turnOn() {
        setEnabled(true)
    }

    private suspend fun turnOff() {
        setEnabled(false)
    }

    private suspend fun moveReminderTo(
        hour: Int,
        minute: Int = 0,
    ) {
        scheduler.changeSettings {
            repository.setTime(
                LocalTime(
                    hour = hour,
                    minute = minute,
                ),
            )
        }
    }

    private fun december(
        day: Int,
        hour: Int,
        minute: Int = 0,
    ): LocalDateTime = LocalDateTime(
        date = LocalDate(
            year = 2026,
            month = 12,
            day = day,
        ),
        time = LocalTime(
            hour = hour,
            minute = minute,
        ),
    )

    private fun prepareScenario(
        now: LocalDateTime,
        timeZone: TimeZone = saoPaulo,
        getTodayReadingReminder: GetTodayReadingReminder = GetTodayReadingReminder { todayReminder },
        notifier: ReadingReminderNotifier = ReadingReminderNotifier(shownReminders::add),
    ) {
        clock = FakeClock(timeZone).apply { dateTime = now }
        alarm = FakeReadingReminderAlarm(clock)
        repository = ReadingReminderRepositoryImpl(FakePreferencesDataStore(emptyPreferences()))
        scheduler = AlarmReadingReminderScheduler(
            repository = repository,
            getTodayReadingReminder = getTodayReadingReminder,
            alarm = alarm,
            notifier = notifier,
            timeZoneProvider = clock::timeZone,
            clock = clock,
        )
        setEnabled = SetReadingReminderEnabledUseCase(
            repository = repository,
            scheduler = scheduler,
        )
    }
}

// The phone's clock: an instant, read and set as the date and time of the zone the phone is in.
private class FakeClock(
    var timeZone: TimeZone,
) : Clock {
    var instant = Instant.DISTANT_PAST
    var dateTime: LocalDateTime
        get() = instant.toLocalDateTime(timeZone)
        set(value) {
            instant = value.toInstant(
                timeZone = timeZone,
                onTransition = TransitionHandler.USE_OFFSET_BEFORE,
            )
        }

    override fun now(): Instant = instant
}

private class FakeReadingReminderAlarm(
    private val clock: FakeClock,
) : ReadingReminderAlarm {
    var instant: Instant? = null
        private set
    val dateTime: LocalDateTime?
        get() = instant?.toLocalDateTime(clock.timeZone)

    override fun set(triggerAtMillis: Long) {
        instant = Instant.fromEpochMilliseconds(triggerAtMillis)
    }

    override fun cancel() {
        instant = null
    }
}
