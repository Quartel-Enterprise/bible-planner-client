package com.quare.bibleplanner.wear.today

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiEvent
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.passage
import com.quare.bibleplanner.wear.planDay
import com.quare.bibleplanner.wear.playingChapter
import com.quare.bibleplanner.wear.playingEpisode
import com.quare.bibleplanner.wear.reading
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearTodayScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchTodayUiEvent>()
    private var nowPlayingClicks = 0
    private val manyPassages = (3..7).map { number -> passage(chapterNumber = number) }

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
    fun `GIVEN any reading WHEN it is drawn THEN the button at the bottom keeps its text`() {
        // Given
        val states = listOf(
            reading(PlanMode.OnTrack),
            reading(PlanMode.Behind),
            reading(PlanMode.OnTrack).copy(queuedMarks = 2),
            reading(PlanMode.Behind).copy(passages = manyPassages),
            reading(PlanMode.OnTrack).copy(
                passages = manyPassages,
                queuedMarks = 2,
            ),
        )
        val drawnState = mutableStateOf(states.first())
        setScreen {
            // Why: a new screen for each, as one that already scrolled keeps its button's size.
            key(drawnState.value) {
                WearTodayScreen(
                    uiState = drawnState.value,
                    nowPlaying = null,
                    onEvent = events::add,
                    onNowPlayingClick = {},
                )
            }
        }

        states.forEach { state ->
            // When
            drawnState.value = state
            compose.waitForIdle()

            // Then
            assertKeepsItsText("Mark read")
        }
    }

    @Test
    fun `GIVEN one passage with a long name WHEN it fits in one line THEN keeps the large type`() {
        // Given
        val passages = listOf(
            passage(
                chapterNumber = 5,
                bookId = BookId.FIRST_TH,
            ),
        )
        var largeSize = TextUnit.Unspecified
        setScreen {
            largeSize = MaterialTheme.typography.titleLarge.fontSize
            WearTodayScreen(
                uiState = reading(PlanMode.OnTrack).copy(passages = passages),
                nowPlaying = null,
                onEvent = events::add,
                onNowPlayingClick = {},
            )
        }

        // When
        val layout = getTextLayout("1 Thessalonians 5")

        // Then
        assertEquals(1, layout.lineCount)
        assertEquals(largeSize, layout.layoutInput.style.fontSize)
        assertKeepsItsText("Mark read")
    }

    @Test
    fun `GIVEN the reading of the day WHEN it is drawn THEN its buttons lie over nothing`() {
        // Given
        prepareScenario(reading(PlanMode.OnTrack))

        // When
        val day = getButtonBounds("Day 87 of 365")

        // Then
        assertTrue(getBounds("Genesis 3").bottom <= day.top)
        assertTrue(day.bottom <= getButtonBounds("Read").top)
    }

    @Test
    fun `GIVEN a reading ahead of the plan WHEN offline THEN still says it is ahead`() {
        // Given
        prepareScenario(reading(PlanMode.Ahead).copy(queuedMarks = 0))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Offline").assertIsDisplayed()
        compose.onNodeWithText("Day 87").assertIsDisplayed()
        compose.onNodeWithText("Ahead").assertIsDisplayed()
        assertKeepsItsText("Mark read")
    }

    @Test
    @Config(qualifiers = "es-w192dp-h192dp-small-notlong-round-watch-xhdpi")
    fun `GIVEN the longest badge WHEN it is drawn THEN takes one line`() {
        // Given
        prepareScenario(
            reading(PlanMode.Ahead).copy(
                dayIndex = 109,
                queuedMarks = 0,
            ),
        )

        // When
        val layout = getTextLayout("Adelantado")

        // Then
        assertEquals(1, layout.lineCount)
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
                nextDay = planDay(),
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

    @Test
    fun `GIVEN nothing playing WHEN it is drawn THEN offers no player`() {
        // Given
        prepareScenario(reading(PlanMode.OnTrack))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithContentDescription("Playing").assertDoesNotExist()
        compose.onNodeWithContentDescription("Paused").assertDoesNotExist()
    }

    @Test
    fun `GIVEN an episode playing WHEN tapping its name THEN asks for its player`() {
        // Given
        prepareScenario(
            state = reading(PlanMode.OnTrack),
            nowPlaying = playingEpisode(),
        )

        // When
        clickOn("The fall")

        // Then
        assertEquals(1, nowPlayingClicks)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `GIVEN a chapter paused WHEN it is drawn THEN says it is paused`() {
        // Given
        prepareScenario(
            state = reading(PlanMode.OnTrack).copy(passages = listOf(passage(chapterNumber = 4))),
            nowPlaying = playingChapter(isPlaying = false),
        )

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Genesis 3").assertIsDisplayed()
        compose.onNode(hasContentDescription("Paused")).assertExists()
    }

    @Test
    fun `GIVEN a long title playing and the largest text WHEN it is drawn THEN all of it fits the screen`() {
        // Given
        val title = "The Book of the Covenant and the mountain"
        val states = listOf(
            reading(PlanMode.OnTrack),
            reading(PlanMode.Behind).copy(passages = manyPassages),
            reading(PlanMode.OnTrack).copy(queuedMarks = 2),
        )
        val drawnState = mutableStateOf(states.first())
        setScreen(LARGEST_FONT_SCALE) {
            key(drawnState.value) {
                WearTodayScreen(
                    uiState = drawnState.value,
                    nowPlaying = playingEpisode(title),
                    onEvent = events::add,
                    onNowPlayingClick = {},
                )
            }
        }

        states.forEach { state ->
            // When
            drawnState.value = state
            compose.waitForIdle()

            // Then
            assertKeepsItsText("Mark read")
            assertFitsRoundScreen(title)
        }
    }

    @Test
    fun `GIVEN nothing left to read and the largest text WHEN something is playing THEN offers its player`() {
        // Given
        val states = listOf(
            WatchTodayUiState.UpToDate(
                mode = PlanMode.CaughtUp,
                nextDay = planDay(),
                nextDayIndex = 88,
                nextPassages = listOf(passage(chapterNumber = 4)),
                streakDays = 5,
                queuedMarks = null,
            ) to "Read ahead",
            WatchTodayUiState.PlanDone(
                totalDays = 365,
                queuedMarks = null,
            ) to "Open on phone",
        )
        val drawnState = mutableStateOf<WatchTodayUiState>(states.first().first)
        setScreen(LARGEST_FONT_SCALE) {
            key(drawnState.value) {
                WearTodayScreen(
                    uiState = drawnState.value,
                    nowPlaying = playingEpisode(),
                    onEvent = events::add,
                    onNowPlayingClick = {},
                )
            }
        }

        states.forEach { (state, buttonText) ->
            // When
            drawnState.value = state
            compose.waitForIdle()

            // Then
            compose.onNodeWithText("The fall").assertIsDisplayed()
            assertKeepsItsText(buttonText)
        }
    }

    private fun prepareScenario(
        state: WatchTodayUiState,
        fontScale: Float = 1f,
        nowPlaying: WatchNowPlayingModel? = null,
    ) {
        setScreen(fontScale) {
            WearTodayScreen(
                uiState = state,
                nowPlaying = nowPlaying,
                onEvent = events::add,
                onNowPlayingClick = { nowPlayingClicks++ },
            )
        }
    }

    private companion object {
        const val LARGEST_FONT_SCALE = 1.24f
    }
}
