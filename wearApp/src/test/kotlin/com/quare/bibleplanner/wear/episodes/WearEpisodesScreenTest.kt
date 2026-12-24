package com.quare.bibleplanner.wear.episodes

import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals

class WearEpisodesScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchEpisodesUiEvent>()

    @Test
    fun `GIVEN an episode heard partway WHEN tapping its page THEN goes on with it or opens the list`() {
        // Given
        prepareScenario(
            WatchEpisodesUiState.Loaded(
                bookId = BookId.GEN,
                episodeNumber = 2,
                title = "The fall",
                minutes = 13,
                kind = ContinueEpisodeKind.CONTINUE,
            ),
        )

        // When
        clickOn("Listen")
        clickOn("All episodes")

        // Then
        compose.onNodeWithText("CONTINUE LISTENING").assertExists()
        assertEquals(
            listOf(
                WatchEpisodesUiEvent.OnListenClick,
                WatchEpisodesUiEvent.OnAllEpisodesClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a title of two lines WHEN it is drawn THEN the button at the bottom keeps its text`() {
        // Given
        prepareScenario(
            WatchEpisodesUiState.Loaded(
                bookId = BookId.EXO,
                episodeNumber = 9,
                title = "The Book of the Covenant",
                minutes = 12,
                kind = ContinueEpisodeKind.START,
            ),
        )

        // When
        compose.waitForIdle()

        // Then
        assertKeepsItsText("Listen")
    }

    private fun prepareScenario(state: WatchEpisodesUiState) {
        setScreen {
            WearEpisodesScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }
}
