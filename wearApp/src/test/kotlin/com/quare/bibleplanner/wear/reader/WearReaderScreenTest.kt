package com.quare.bibleplanner.wear.reader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiEvent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.passage
import org.junit.Test
import kotlin.test.assertEquals

class WearReaderScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchReaderUiEvent>()
    private val verses = WatchReaderContent.Verses(
        listOf(
            WatchVerseModel(
                number = 1,
                text = "Now the snake was more subtle.",
            ),
        ),
    )

    @Test
    fun `GIVEN a chapter WHEN it is drawn THEN shows its title and where it is in the day`() {
        // Given
        prepareScenario(verses)

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("Genesis 3").assertIsDisplayed()
        compose.onNodeWithText("Chapter 1 of 2").assertIsDisplayed()
        compose.onNodeWithText("WEB").assertIsDisplayed()
    }

    @Test
    fun `GIVEN a chapter read to its end WHEN tapping what is under it THEN listens to it and goes on`() {
        // Given
        prepareScenario(verses)

        // When
        scrollTo("Listen to chapter")
        clickOn("Listen to chapter")
        scrollTo("Next · Genesis 4")
        clickOn("Next · Genesis 4")

        // Then
        assertEquals(
            listOf(
                WatchReaderUiEvent.OnListenClick,
                WatchReaderUiEvent.OnNextClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN no connection and no text WHEN tapping try again THEN asks for the chapter`() {
        // Given
        prepareScenario(WatchReaderContent.NoConnection)

        // When
        clickOn("Try again")

        // Then
        assertEquals(listOf<WatchReaderUiEvent>(WatchReaderUiEvent.OnRetryClick), events)
    }

    @Test
    fun `GIVEN a chapter WHEN tapping its version THEN opens the versions`() {
        // Given
        prepareScenario(verses)

        // When
        clickOn("WEB")

        // Then
        assertEquals(listOf<WatchReaderUiEvent>(WatchReaderUiEvent.OnVersionClick), events)
    }

    @Test
    fun `GIVEN the largest text WHEN a chapter is drawn THEN its version is not cut by the edge`() {
        // Given
        prepareScenario(
            content = verses,
            fontScale = 1.24f,
        )

        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen("WEB")
    }

    @Test
    fun `GIVEN no connection in the version just picked WHEN tapping the version THEN goes back to the versions`() {
        // Given
        prepareScenario(WatchReaderContent.NoConnection)

        // When
        scrollTo("WEB")
        clickOn("WEB")

        // Then
        assertEquals(listOf<WatchReaderUiEvent>(WatchReaderUiEvent.OnVersionClick), events)
    }

    private fun prepareScenario(
        content: WatchReaderContent,
        fontScale: Float = 1f,
    ) {
        setScreen(fontScale) {
            WearReaderScreen(
                uiState = WatchReaderUiState.Loaded(
                    passage = passage(chapterNumber = 3),
                    versionId = "WEB",
                    position = 1,
                    totalPassages = 2,
                    nextPassage = passage(chapterNumber = 4),
                    content = content,
                ),
                onEvent = events::add,
            )
        }
    }
}
