package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.windows.bridge.screen.readingplan.PassageState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class WindowsReadingNotificationsTest {
    private val time = LocalTime.parse("08:30")
    private val today = LocalDate.parse("2026-12-26")
    private val tomorrow = LocalDate.parse("2026-12-27")
    private val states = mutableListOf<RemindersState>()
    private lateinit var notifications: WindowsReadingNotifications

    @Test
    fun `GIVEN a scheduler that planned nothing yet WHEN observing THEN nothing is emitted`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(emptyList(), states)
    }

    @Test
    fun `GIVEN no plan WHEN dismissing the shown ones THEN nothing is emitted`() = runTest {
        // Given
        prepareScenario()

        // When
        notifications.dismissShownExcept(setOf(today))
        runCurrent()

        // Then
        assertEquals(emptyList(), states)
    }

    @Test
    fun `GIVEN the days to read WHEN planning them THEN emits the time and each day with no unread dates`() = runTest {
        // Given
        prepareScenario()
        val reminders = listOf(
            reminder(
                date = today,
                dayNumber = 2,
                passages = listOf(
                    passage(
                        bookId = BookId.GEN,
                        chapterRanges = "4-6",
                    ),
                    passage(
                        bookId = BookId.REV,
                        chapterRanges = null,
                    ),
                ),
                message = ReadingReminderMessage.KeepStreak(days = 29),
            ),
            reminder(
                date = tomorrow,
                dayNumber = 3,
                passages = emptyList(),
                message = ReadingReminderMessage.CatchUp,
            ),
        )

        // When
        plan(reminders)
        runCurrent()

        // Then
        assertEquals(
            RemindersState(
                time = time,
                planned = listOf(
                    PlannedReminderState(
                        date = today,
                        plan = ReadingPlanType.CHRONOLOGICAL,
                        weekNumber = 5,
                        dayNumber = 2,
                        passages = listOf(
                            PassageState(
                                bookId = "GEN",
                                chapterRanges = "4-6",
                            ),
                            PassageState(
                                bookId = "REV",
                                chapterRanges = null,
                            ),
                        ),
                        dayIndex = 30,
                        dayCount = 364,
                        message = ReminderMessageKind.KEEP_STREAK,
                        streakDays = 29,
                    ),
                    PlannedReminderState(
                        date = tomorrow,
                        plan = ReadingPlanType.CHRONOLOGICAL,
                        weekNumber = 5,
                        dayNumber = 3,
                        passages = emptyList(),
                        dayIndex = 31,
                        dayCount = 364,
                        message = ReminderMessageKind.CATCH_UP,
                        streakDays = null,
                    ),
                ),
                unreadDates = null,
            ),
            states.single(),
        )
    }

    @Test
    fun `GIVEN a plan WHEN dismissing the shown ones THEN adds the unread dates in order`() = runTest {
        // Given
        prepareScenario()
        plan(listOf(reminder(date = tomorrow)))
        runCurrent()

        // When
        notifications.dismissShownExcept(linkedSetOf(tomorrow, today))
        runCurrent()

        // Then
        assertEquals(states.first().copy(unreadDates = listOf(today, tomorrow)), states.last())
    }

    @Test
    fun `GIVEN a plan WHEN dismissing with every day read THEN the unread dates are empty and not null`() = runTest {
        // Given
        prepareScenario()
        plan(listOf(reminder(date = tomorrow)))

        // When
        notifications.dismissShownExcept(emptySet())
        runCurrent()

        // Then
        assertEquals(emptyList(), states.last().unreadDates)
    }

    @Test
    fun `GIVEN a plan with unread dates WHEN planning again THEN replaces it with no unread dates`() = runTest {
        // Given
        prepareScenario()
        plan(listOf(reminder(date = today)))
        notifications.dismissShownExcept(setOf(today))
        runCurrent()
        val newTime = LocalTime.parse("21:05")

        // When
        plan(
            reminders = listOf(reminder(date = tomorrow)),
            time = newTime,
        )
        runCurrent()

        // Then
        val state = states.last()
        assertEquals(newTime, state.time)
        assertEquals(listOf(tomorrow), state.planned.map(PlannedReminderState::date))
        assertEquals(null, state.unreadDates)
    }

    @Test
    fun `GIVEN a plan WHEN the reminder is turned off THEN an empty plan is emitted`() = runTest {
        // Given
        prepareScenario()
        plan(listOf(reminder(date = tomorrow)))
        runCurrent()

        // When
        plan(emptyList())
        runCurrent()

        // Then
        assertEquals(
            RemindersState(
                time = time,
                planned = emptyList(),
                unreadDates = null,
            ),
            states.last(),
        )
    }

    @Test
    fun `GIVEN no plan yet WHEN the first one is empty THEN it is emitted`() = runTest {
        // Given
        prepareScenario()

        // When
        plan(emptyList())
        runCurrent()

        // Then
        assertEquals(emptyList(), states.single().planned)
    }

    private suspend fun plan(
        reminders: List<PlannedReadingReminderModel>,
        time: LocalTime = this.time,
    ) {
        notifications.replacePlanned(
            reminders = reminders,
            snoozed = null,
            time = time,
            language = Language.ENGLISH,
        )
    }

    private fun reminder(
        date: LocalDate,
        dayNumber: Int = 1,
        passages: List<PassageModel> = emptyList(),
        message: ReadingReminderMessage = ReadingReminderMessage.Today,
    ): PlannedReadingReminderModel = PlannedReadingReminderModel(
        date = date,
        reminder = ReadingReminderModel(
            location = PlanDayLocationModel(
                weekNumber = 5,
                dayNumber = dayNumber,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
            ),
            passages = passages,
            dayIndex = 28 + dayNumber,
            totalDays = 364,
            message = message,
        ),
    )

    private fun passage(
        bookId: BookId,
        chapterRanges: String?,
    ): PassageModel = PassageModel(
        bookId = bookId,
        chapters = emptyList(),
        isRead = false,
        chapterRanges = chapterRanges,
    )

    private fun TestScope.prepareScenario() {
        notifications = WindowsReadingNotifications()
        backgroundScope.launch { notifications.state.collect(states::add) }
    }
}
