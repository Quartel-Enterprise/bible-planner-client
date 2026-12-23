package com.quare.bibleplanner.wear.listening

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiEvent
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals

class WearListeningScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchListeningUiEvent>()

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

    private fun prepareScenario(state: WatchListeningUiState) {
        setScreen {
            WearListeningScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }
}
