package com.quare.bibleplanner.wear.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiEvent
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.passage
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearTodayScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchTodayUiEvent>()
    private val day = PlanDayLocationModel(
        dayNumber = 3,
        weekNumber = 13,
        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
    )

    @Test
    fun `GIVEN the reading of the day WHEN it is drawn THEN shows the passage and its day`() {
        // Given
        prepareScenario(reading(PlanMode.OnTrack))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("TODAY'S READING").assertIsDisplayed()
        compose.onNodeWithText("Genesis 3").assertIsDisplayed()
        compose.onNodeWithText("Day 87 of 365").assertIsDisplayed()
    }

    @Test
    fun `GIVEN the reading of the day WHEN tapping its actions THEN asks for each of them`() {
        // Given
        prepareScenario(reading(PlanMode.OnTrack))

        // When
        clickOn("Mark as read")
        clickOn("Read")
        clickOn("Listen")

        // Then
        assertEquals(
            listOf(
                WatchTodayUiEvent.OnMarkAsReadClick,
                WatchTodayUiEvent.OnReadClick,
                WatchTodayUiEvent.OnListenClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN the largest text WHEN marking the reading THEN the passage and the button both fit`() {
        // Given
        RuntimeEnvironment.setFontScale(LARGEST_FONT_SCALE)
        prepareScenario(reading(PlanMode.OnTrack))

        // When
        clickOn("Mark as read")

        // Then
        assertFitsRoundScreen("Genesis 3")
        assertTrue(getBounds("Genesis 3").bottom <= getBounds("Mark as read").top)
        assertEquals(listOf<WatchTodayUiEvent>(WatchTodayUiEvent.OnMarkAsReadClick), events)
    }

    @Test
    fun `GIVEN a reading left behind WHEN it is drawn THEN calls it overdue`() {
        // Given
        prepareScenario(reading(PlanMode.Behind))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Day 87").assertIsDisplayed()
        compose.onNodeWithText("Overdue").assertIsDisplayed()
    }

    @Test
    fun `GIVEN marks waiting for a connection WHEN it is drawn THEN counts them`() {
        // Given
        prepareScenario(reading(PlanMode.OnTrack).copy(queuedMarks = 2))

        // When
        compose.waitForIdle()

        // Then
        scrollTo("Offline · 2 marks in the queue")
        compose.onNodeWithText("Offline · 2 marks in the queue").assertIsDisplayed()
    }

    @Test
    fun `GIVEN nothing left for today WHEN tapping read ahead THEN asks for the next day`() {
        // Given
        prepareScenario(
            WatchTodayUiState.UpToDate(
                mode = PlanMode.CaughtUp,
                nextDay = day,
                nextDayIndex = 88,
                nextPassages = listOf(passage(chapterNumber = 4)),
                streakDays = 5,
                queuedMarks = null,
            ),
        )

        // When
        clickOn("Read ahead")

        // Then
        compose.onNodeWithText("Tomorrow · Day 88").assertExists()
        assertEquals(listOf<WatchTodayUiEvent>(WatchTodayUiEvent.OnReadAheadClick), events)
    }

    @Test
    fun `GIVEN a finished plan WHEN tapping its button THEN asks to go on with it on the phone`() {
        // Given
        prepareScenario(
            WatchTodayUiState.PlanDone(
                totalDays = 365,
                queuedMarks = null,
            ),
        )

        // When
        clickOn("Open on phone")

        // Then
        compose.onNodeWithText("Plan complete!").assertExists()
        assertEquals(listOf<WatchTodayUiEvent>(WatchTodayUiEvent.OnOpenOnPhoneClick), events)
    }

    private fun reading(mode: PlanMode): WatchTodayUiState.Reading = WatchTodayUiState.Reading(
        mode = mode,
        day = day,
        dayIndex = 87,
        totalDays = 365,
        passages = listOf(passage(chapterNumber = 3)),
        streakDays = 12,
        queuedMarks = null,
    )

    private fun prepareScenario(state: WatchTodayUiState) {
        setScreen {
            WearTodayScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }

    private companion object {
        const val LARGEST_FONT_SCALE = 1.24f
    }
}
