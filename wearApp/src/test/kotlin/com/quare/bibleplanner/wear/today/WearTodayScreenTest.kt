package com.quare.bibleplanner.wear.today

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiEvent
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.passage
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearTodayScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchTodayUiEvent>()

    // Why: EdgeButton fades its text out as it gets shorter than this.
    private val oneLineButtonHeight = 40.dp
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
        clickOn("Mark read")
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
    fun `GIVEN the largest text WHEN it is drawn THEN the passage fits above the button`() {
        // Given
        prepareScenario(
            state = reading(PlanMode.OnTrack),
            fontScale = LARGEST_FONT_SCALE,
        )

        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen("Genesis 3")
        assertTrue(getBounds("Genesis 3").bottom <= getBounds("Mark read").top)
    }

    @Test
    fun `GIVEN a small watch WHEN each reading is drawn THEN the button at the bottom keeps room for its text`() {
        // Given
        val states = listOf(
            reading(PlanMode.OnTrack),
            reading(PlanMode.Behind),
            reading(PlanMode.OnTrack).copy(queuedMarks = 2),
        )
        val drawnState = mutableStateOf(states.first())
        setScreen {
            // Why: a new screen for each, as one that already scrolled keeps its button's size.
            key(drawnState.value) {
                WearTodayScreen(
                    uiState = drawnState.value,
                    onEvent = events::add,
                )
            }
        }

        // When
        val buttonHeights = states.map { state ->
            drawnState.value = state
            compose.waitForIdle()
            compose.onNode(hasText("Mark read") and hasClickAction()).getBoundsInRoot().height
        }

        // Then
        assertTrue(
            actual = buttonHeights.all { height -> height >= oneLineButtonHeight },
            message = "The button is $buttonHeights tall",
        )
    }

    @Test
    fun `GIVEN rows closer than a fingertip WHEN tapping beside a small button THEN still reaches it`() {
        // Given
        prepareScenario(reading(PlanMode.OnTrack))

        // When
        compose.onNode(hasText("Read") and hasClickAction()).performTouchInput {
            click(
                Offset(
                    x = centerX,
                    y = bottom + 6.dp.toPx(),
                ),
            )
        }

        // Then
        assertEquals(listOf<WatchTodayUiEvent>(WatchTodayUiEvent.OnReadClick), events)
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
        scrollTo("Offline · 2 queued")
        compose.onNodeWithText("Offline · 2 queued").assertIsDisplayed()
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

    private fun prepareScenario(
        state: WatchTodayUiState,
        fontScale: Float = 1f,
    ) {
        setScreen(fontScale) {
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
