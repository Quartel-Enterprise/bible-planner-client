package com.quare.bibleplanner.feature.dayreadingcomplete.presentation.reminder

import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.ReadingReminderOfferUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadingReminderOfferTest {
    private val storedTime = LocalTime(
        hour = 21,
        minute = 15,
    )
    private val turnedOffSettings = ReadingReminderSettingsModel(
        isEnabled = false,
        time = storedTime,
    )
    private val shownEvent = "reading_reminder_offer_shown" to emptyMap<String, Any>()
    private val declinedEvent = "reading_reminder_offer_declined" to emptyMap<String, Any>()
    private lateinit var reminder: FakeReadingReminder
    private lateinit var reviewSession: ReviewSession
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var offer: ReadingReminderOffer

    @Test
    fun `GIVEN a reminder worth offering WHEN loading THEN offers it at the stored time`() = runTest {
        // Given
        prepareScenario()

        // When
        offer.load()

        // Then
        assertEquals(ReadingReminderOfferUiState.Offered(storedTime), offer.state.value)
        assertEquals(listOf(shownEvent), trackedEvents)
    }

    @Test
    fun `GIVEN a reminder not to offer WHEN loading THEN stays hidden and tracks nothing`() = runTest {
        // Given
        prepareScenario(shouldOffer = false)

        // When
        offer.load()

        // Then
        assertEquals(ReadingReminderOfferUiState.Hidden, offer.state.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a reminder worth offering WHEN loading THEN neither settles the offer nor interrupts the review`() =
        runTest {
            // Given
            prepareScenario()

            // When
            offer.load()

            // Then
            assertEquals(0, reminder.settleCount)
            assertFalse(reviewSession.isInterrupted)
        }

    @Test
    fun `GIVEN notifications already allowed WHEN accepting THEN turns the reminder on without a system prompt`() =
        runTest {
            // Given
            prepareScenario(permissionStatus = NotificationPermissionStatus.GRANTED)
            offer.load()

            // When
            offer.accept()

            // Then
            assertEquals(0, reminder.promptCount)
            assertReminderTurnedOn()
        }

    @Test
    fun `GIVEN notifications not asked for yet WHEN accepting and allowing them THEN turns the reminder on`() =
        runTest {
            // Given
            prepareScenario()
            offer.load()

            // When
            offer.accept()

            // Then
            assertEquals(1, reminder.promptCount)
            assertReminderTurnedOn()
        }

    @Test
    fun `GIVEN notifications not asked for yet WHEN accepting and denying them THEN says they are not allowed`() =
        runTest {
            // Given
            prepareScenario(promptResult = NotificationPermissionPromptResult.DENIED)
            offer.load()

            // When
            offer.accept()

            // Then
            assertReminderNotAllowed()
        }

    @Test
    fun `GIVEN notifications denied for good WHEN accepting THEN says they are not allowed`() = runTest {
        // Given
        prepareScenario(promptResult = NotificationPermissionPromptResult.PERMANENTLY_DENIED)
        offer.load()

        // When
        offer.accept()

        // Then
        assertReminderNotAllowed()
    }

    @Test
    fun `GIVEN notifications blocked since the offer showed WHEN accepting THEN shows no system prompt`() = runTest {
        // Given
        prepareScenario()
        offer.load()
        reminder.permissionStatus = NotificationPermissionStatus.BLOCKED

        // When
        offer.accept()

        // Then
        assertEquals(0, reminder.promptCount)
        assertReminderNotAllowed()
    }

    @Test
    fun `GIVEN the answer being stored WHEN the sheet closes THEN the accepted reminder still turns on`() = runTest {
        // Given
        val settleGate = CompletableDeferred<Unit>()
        prepareScenario(permissionStatus = NotificationPermissionStatus.GRANTED)
        reminder.settleGate = settleGate
        offer.load()
        val accepting = launch { offer.accept() }
        runCurrent()

        // When
        accepting.cancel()
        settleGate.complete(Unit)
        runCurrent()

        // Then
        assertReminderTurnedOn()
    }

    @Test
    fun `GIVEN an offer WHEN the system prompt is still unanswered THEN the offer is not settled yet`() = runTest {
        // Given
        prepareScenario(promptGate = CompletableDeferred())
        offer.load()

        // When
        launchAccept()

        // Then
        assertEquals(1, reminder.promptCount)
        assertEquals(0, reminder.settleCount)
        assertTrue(reviewSession.isInterrupted)
        assertEquals(turnedOffSettings, reminder.settings.value)
        assertEquals(listOf(shownEvent), trackedEvents)
    }

    @Test
    fun `GIVEN the system prompt on the screen WHEN accepting again THEN asks only once`() = runTest {
        // Given
        prepareScenario(promptGate = CompletableDeferred())
        offer.load()
        launchAccept()

        // When
        launchAccept()

        // Then
        assertEquals(1, reminder.promptCount)
        assertEquals(0, reminder.settleCount)
    }

    @Test
    fun `GIVEN the system prompt on the screen WHEN declining THEN the offer waits for the prompt`() = runTest {
        // Given
        prepareScenario(promptGate = CompletableDeferred())
        offer.load()
        launchAccept()

        // When
        offer.decline()

        // Then
        assertEquals(ReadingReminderOfferUiState.Offered(storedTime), offer.state.value)
        assertEquals(0, reminder.settleCount)
        assertEquals(listOf(shownEvent), trackedEvents)
    }

    @Test
    fun `GIVEN the system prompt on the screen WHEN the sheet closes THEN the offer stays for the next day`() =
        runTest {
            // Given
            val promptGate = CompletableDeferred<Unit>()
            prepareScenario(promptGate = promptGate)
            offer.load()
            val accepting = launch { offer.accept() }
            runCurrent()

            // When
            accepting.cancel()
            promptGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(0, reminder.settleCount)
            assertEquals(turnedOffSettings, reminder.settings.value)
            assertEquals(listOf(shownEvent), trackedEvents)
        }

    @Test
    fun `GIVEN an answer that failed to be stored WHEN accepting again THEN turns the reminder on`() = runTest {
        // Given
        prepareScenario(permissionStatus = NotificationPermissionStatus.GRANTED)
        reminder.settleError = IllegalStateException("disk full")
        offer.load()
        offer.accept()
        reminder.settleError = null

        // When
        offer.accept()

        // Then
        assertReminderTurnedOn()
    }

    @Test
    fun `GIVEN an answer that fails to be stored WHEN declining THEN still hides the offer`() = runTest {
        // Given
        prepareScenario()
        reminder.settleError = IllegalStateException("disk full")
        offer.load()

        // When
        offer.decline()

        // Then
        assertEquals(ReadingReminderOfferUiState.Hidden, offer.state.value)
    }

    @Test
    fun `GIVEN an offer WHEN declining THEN hides and settles it without turning anything on`() = runTest {
        // Given
        prepareScenario()
        offer.load()

        // When
        offer.decline()

        // Then
        assertEquals(ReadingReminderOfferUiState.Hidden, offer.state.value)
        assertEquals(1, reminder.settleCount)
        assertEquals(0, reminder.promptCount)
        assertEquals(turnedOffSettings, reminder.settings.value)
        assertTrue(reviewSession.isInterrupted)
        assertEquals(listOf(shownEvent, declinedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN a declined offer WHEN accepting THEN does nothing`() = runTest {
        // Given
        prepareScenario()
        offer.load()
        offer.decline()

        // When
        offer.accept()

        // Then
        assertEquals(ReadingReminderOfferUiState.Hidden, offer.state.value)
        assertEquals(1, reminder.settleCount)
        assertEquals(0, reminder.promptCount)
        assertEquals(turnedOffSettings, reminder.settings.value)
        assertEquals(listOf(shownEvent, declinedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN an accepted offer WHEN declining THEN keeps the reminder on`() = runTest {
        // Given
        prepareScenario()
        offer.load()
        offer.accept()

        // When
        offer.decline()

        // Then
        assertReminderTurnedOn()
    }

    @Test
    fun `GIVEN no offer WHEN accepting THEN does nothing`() = runTest {
        // Given
        prepareScenario(shouldOffer = false)
        offer.load()

        // When
        offer.accept()

        // Then
        assertNothingAnswered()
    }

    @Test
    fun `GIVEN no offer WHEN declining THEN does nothing`() = runTest {
        // Given
        prepareScenario(shouldOffer = false)
        offer.load()

        // When
        offer.decline()

        // Then
        assertNothingAnswered()
    }

    private fun TestScope.launchAccept() {
        backgroundScope.launch { offer.accept() }
        runCurrent()
    }

    private fun assertReminderTurnedOn() {
        assertEquals(ReadingReminderOfferUiState.TurnedOn(storedTime), offer.state.value)
        assertEquals(turnedOffSettings.copy(isEnabled = true), reminder.settings.value)
        assertAccepted(isEnabled = true)
    }

    private fun assertReminderNotAllowed() {
        assertEquals(ReadingReminderOfferUiState.NotAllowed, offer.state.value)
        assertEquals(turnedOffSettings, reminder.settings.value)
        assertAccepted(isEnabled = false)
    }

    private fun assertAccepted(isEnabled: Boolean) {
        assertEquals(1, reminder.settleCount)
        assertTrue(reviewSession.isInterrupted)
        assertEquals(
            expected = listOf(
                shownEvent,
                "reading_reminder_offer_accepted" to mapOf<String, Any>("is_enabled" to isEnabled),
            ),
            actual = trackedEvents,
        )
    }

    private fun assertNothingAnswered() {
        assertEquals(ReadingReminderOfferUiState.Hidden, offer.state.value)
        assertEquals(0, reminder.settleCount)
        assertEquals(0, reminder.promptCount)
        assertEquals(turnedOffSettings, reminder.settings.value)
        assertFalse(reviewSession.isInterrupted)
        assertTrue(trackedEvents.isEmpty())
    }

    private fun prepareScenario(
        shouldOffer: Boolean = true,
        permissionStatus: NotificationPermissionStatus = NotificationPermissionStatus.CAN_ASK,
        promptResult: NotificationPermissionPromptResult = NotificationPermissionPromptResult.GRANTED,
        promptGate: CompletableDeferred<Unit>? = null,
    ) {
        trackedEvents = mutableListOf()
        reviewSession = ReviewSession(currentTimestampProvider = { 0L })
        reminder = FakeReadingReminder().also {
            it.settings.value = turnedOffSettings
            it.shouldOffer = shouldOffer
            it.permissionStatus = permissionStatus
            it.promptResult = promptResult
            it.promptGate = promptGate
        }
        offer = reminder.createOffer(
            reviewSession = reviewSession,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
