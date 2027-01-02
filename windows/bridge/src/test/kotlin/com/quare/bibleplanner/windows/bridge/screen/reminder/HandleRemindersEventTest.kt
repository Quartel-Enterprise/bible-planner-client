package com.quare.bibleplanner.windows.bridge.screen.reminder

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
internal class HandleRemindersEventTest {
    private val location = PlanDayLocationModel(
        weekNumber = 2,
        dayNumber = 5,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )
    private val openDay = RemindersEvent.OpenDay(
        plan = ReadingPlanType.CHRONOLOGICAL,
        weekNumber = 2,
        dayNumber = 5,
    )
    private val markRead = RemindersEvent.MarkRead(
        plan = ReadingPlanType.CHRONOLOGICAL,
        weekNumber = 2,
        dayNumber = 5,
    )
    private val snooze = RemindersEvent.Snooze(
        plan = ReadingPlanType.CHRONOLOGICAL,
        weekNumber = 2,
        dayNumber = 5,
    )
    private val originalLogWriters = Logger.config.logWriterList
    private val logWriter = RecordingLogWriter()
    private val steps = mutableListOf<Step>()
    private lateinit var permission: WindowsNotificationPermission
    private lateinit var handleEvent: HandleRemindersEvent

    @BeforeTest
    fun setUp() {
        Logger.setLogWriters(logWriter)
    }

    @AfterTest
    fun tearDown() {
        Logger.setLogWriters(originalLogWriters)
    }

    private val answeredPresses = mutableListOf<RemindersEvent>()

    @Test
    fun `GIVEN two buttons pressed WHEN handling each THEN the answers say which one they are of`() = runTest {
        // Given
        prepareScenario()
        val presses = listOf(
            RemindersEvent.Snooze(
                plan = ReadingPlanType.BOOKS,
                weekNumber = 1,
                dayNumber = 3,
            ),
            RemindersEvent.MarkRead(
                plan = ReadingPlanType.BOOKS,
                weekNumber = 1,
                dayNumber = 4,
            ),
        )

        // When
        presses.forEach { press -> handleEvent(press) }

        // Then
        assertEquals<List<RemindersEvent>>(presses, answeredPresses)
    }

    @Test
    fun `GIVEN a clicked notification WHEN handling it THEN only opens its day of its plan`() = runTest {
        // Given
        prepareScenario()

        // When
        handleEvent(openDay)

        // Then
        assertEquals(listOf<Step>(Step.Opened(location)), steps)
    }

    @Test
    fun `GIVEN notifications blocked WHEN handling it THEN the permission says so and nothing else happens`() =
        runTest {
            // Given
            prepareScenario()

            // When
            handleEvent(RemindersEvent.SetAllowed(isAllowed = false))

            // Then
            assertEquals(NotificationPermissionStatus.BLOCKED, permission.status.value)
            assertEquals(emptyList(), steps)
        }

    @Test
    fun `GIVEN a day to read WHEN marking it as read THEN marks it and plans again and then answers once`() = runTest {
        // Given
        prepareScenario()

        // When
        handleEvent(markRead)

        // Then
        assertEquals(listOf(Step.MarkedRead(location), Step.PlannedAgain, Step.Answered), steps)
        assertEquals(emptyList(), logWriter.errorMessages)
    }

    @Test
    fun `GIVEN a plan that takes long WHEN marking a day as read THEN does not answer before it ends`() = runTest {
        // Given
        val planEnd = CompletableDeferred<Unit>()
        prepareScenario(planAgain = planEnd::await)

        // When
        backgroundScope.launch { handleEvent(markRead) }
        runCurrent()
        val stepsBeforeEnd = steps.toList()
        planEnd.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf<Step>(Step.MarkedRead(location)), stepsBeforeEnd)
        assertEquals(listOf(Step.MarkedRead(location), Step.PlannedAgain, Step.Answered), steps)
    }

    @Test
    fun `GIVEN a mark that fails WHEN marking a day as read THEN logs it and still answers once`() = runTest {
        // Given
        prepareScenario(markRead = { throw IllegalStateException("boom") })

        // When
        handleEvent(markRead)

        // Then
        assertEquals(listOf<String?>("boom"), logWriter.errorMessages)
        assertEquals(1, steps.count { step -> step == Step.Answered })
    }

    @Test
    fun `GIVEN a plan that fails WHEN marking a day as read THEN logs it and still answers once`() = runTest {
        // Given
        prepareScenario(planAgain = { throw IllegalStateException("boom") })

        // When
        handleEvent(markRead)

        // Then
        assertEquals(listOf<String?>("boom"), logWriter.errorMessages)
        assertEquals(listOf(Step.MarkedRead(location), Step.Answered), steps)
    }

    @Test
    fun `GIVEN a day to read WHEN snoozing it THEN puts it off and then answers once`() = runTest {
        // Given
        prepareScenario()

        // When
        handleEvent(snooze)

        // Then
        assertEquals(listOf(Step.Snoozed(location), Step.Answered), steps)
        assertEquals(emptyList(), logWriter.errorMessages)
    }

    @Test
    fun `GIVEN a snooze that fails WHEN snoozing a day THEN logs it and still answers once`() = runTest {
        // Given
        prepareScenario(snooze = { throw IllegalStateException("boom") })

        // When
        handleEvent(snooze)

        // Then
        assertEquals(listOf<String?>("boom"), logWriter.errorMessages)
        assertEquals(listOf<Step>(Step.Answered), steps)
    }

    @Test
    fun `GIVEN a cancelled mark WHEN marking a day as read THEN the cancellation goes on and is not logged`() =
        runTest {
            // Given
            prepareScenario(markRead = { throw CancellationException("closed") })

            // When
            val result = runCatching { handleEvent(markRead) }

            // Then
            assertIs<CancellationException>(result.exceptionOrNull())
            assertEquals(emptyList(), logWriter.errorMessages)
        }

    @Test
    fun `GIVEN a cancelled snooze WHEN snoozing a day THEN the cancellation goes on and is not logged`() = runTest {
        // Given
        prepareScenario(snooze = { throw CancellationException("closed") })

        // When
        val result = runCatching { handleEvent(snooze) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
        assertEquals(emptyList(), logWriter.errorMessages)
    }

    private sealed interface Step {
        data class Opened(
            val location: PlanDayLocationModel,
        ) : Step

        data class MarkedRead(
            val location: PlanDayLocationModel,
        ) : Step

        data class Snoozed(
            val location: PlanDayLocationModel,
        ) : Step

        data object PlannedAgain : Step

        data object Answered : Step
    }

    private class RecordingLogWriter : LogWriter() {
        val errorMessages = mutableListOf<String?>()

        override fun log(
            severity: Severity,
            message: String,
            tag: String,
            throwable: Throwable?,
        ) {
            if (severity == Severity.Error) errorMessages += throwable?.message
        }
    }

    // Why: each step is recorded once its work ends, so one that fails or still runs is not there.
    private fun prepareScenario(
        markRead: suspend () -> Unit = {},
        snooze: suspend () -> Unit = {},
        planAgain: suspend () -> Unit = {},
    ) {
        permission = WindowsNotificationPermission()
        handleEvent = HandleRemindersEvent(
            permission = permission,
            openReminderDay = { location -> steps += Step.Opened(location) },
            markReminderDayRead = { location ->
                markRead()
                steps += Step.MarkedRead(location)
            },
            snoozeReadingReminder = { location ->
                snooze()
                steps += Step.Snoozed(location)
            },
            planAgain = {
                planAgain()
                steps += Step.PlannedAgain
            },
            onAnswered = { press ->
                steps += Step.Answered
                answeredPresses += press
            },
        )
    }
}
