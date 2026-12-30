package com.quare.bibleplanner.wear.listening

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearListeningScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchListeningUiEvent>()

    private val player = WatchListeningUiState.Player(
        title = "Genesis 2",
        verseNumber = 4,
        lastVerseNumber = 25,
        verseText =
            "This is the history of the generations of the heavens and of the earth when they were created, in " +
                "the day that Yahweh God made the earth and the heavens.",
        readRange = null,
        isPlaying = true,
        remainingMinutes = 3,
        progress = 0.2f,
        nextTitle = "Genesis 3",
        outputDevice = null,
        settings = ChapterListeningSettingsModel(
            speed = 1f,
            isAutoNextEnabled = true,
            isWordHighlightEnabled = true,
        ),
        sleepTimer = ListeningSleepTimerOption.OFF,
    )

    @Test
    fun `GIVEN a long verse with the largest text WHEN it is drawn THEN every control stays on the screen`() {
        // Given
        prepareScenario(
            state = player,
            fontScale = LARGEST_FONT_SCALE,
        )

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Genesis 2 · 4 of 25").assertIsDisplayed()
        listOf("Previous verse", "Pause", "Next verse", "Sound", "More options").forEach { description ->
            compose.onNodeWithContentDescription(description).assertIsDisplayed()
        }
    }

    @Test
    fun `GIVEN room for one line WHEN a word further on is read THEN its line is the one shown`() {
        // Given
        val word = "heavens."
        val wordStart = player.verseText.indexOf(word)
        prepareScenario(
            state = player.copy(readRange = wordStart until wordStart + word.length),
            fontScale = LARGEST_FONT_SCALE,
        )

        // When
        compose.waitForIdle()

        // Then
        val layout = getTextLayout(player.verseText)
        val line = layout.getLineForOffset(wordStart)
        val verse = compose.onNodeWithText(player.verseText).fetchSemanticsNode()
        val scrolled = verse.config[SemanticsProperties.VerticalScrollAxisRange].value()
        val lineTop = layout.getLineTop(line)
        val visibleHeight = scrolled + verse.size.height - lineTop
        assertTrue(line > 0)
        assertTrue(lineTop >= scrolled - 1)
        // Why: the last line has some empty space under its letters.
        assertTrue(visibleHeight >= (layout.getLineBottom(line) - lineTop) * 0.9f)
    }

    @Test
    fun `GIVEN a day with more to hear WHEN picking the next chapter in the options THEN asks for it`() {
        // Given
        prepareScenario(player)

        // When
        compose.onNodeWithContentDescription("More options").performClick()
        compose.waitForIdle()
        clickOn("Genesis 3")

        // Then
        assertEquals(listOf<WatchListeningUiEvent>(WatchListeningUiEvent.OnNextChapterClick), events)
    }

    @Test
    fun `GIVEN no headphones on a watch without a speaker WHEN it is drawn THEN offers only the headphones`() {
        // Given
        prepareScenario(WatchListeningUiState.NoOutput(isSpeakerOffered = false))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Connect headphones").assertExists()
        compose.onNodeWithText("Connect").assertExists()
        compose.onNodeWithText("Use the speaker").assertDoesNotExist()
    }

    @Test
    fun `GIVEN a chapter heard to its end WHEN marking it THEN asks to mark it as read`() {
        // Given
        prepareScenario(
            WatchListeningUiState.Finished(
                title = "Genesis 3",
                nextTitle = null,
                canMarkAsRead = true,
            ),
        )

        // When
        clickOn("Mark as read")

        // Then
        assertEquals(listOf<WatchListeningUiEvent>(WatchListeningUiEvent.OnMarkAsReadClick), events)
    }

    @Test
    fun `GIVEN the free chapter of the day used WHEN it is drawn THEN offers the subscription on the phone only`() {
        // Given
        prepareScenario(WatchListeningUiState.LimitReached(isFreeChapterUsed = true))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Open on phone").assertIsDisplayed()
    }

    private fun prepareScenario(
        state: WatchListeningUiState,
        fontScale: Float = 1f,
    ) {
        setScreen(fontScale = fontScale) {
            WearListeningScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }

    private companion object {
        // Why: the largest text size of Wear OS.
        const val LARGEST_FONT_SCALE = 1.24f
    }
}
