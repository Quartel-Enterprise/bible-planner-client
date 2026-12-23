package com.quare.bibleplanner.wear.episodes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowModel
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowStatus
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchNextEpisodeModel
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals

class WearEpisodeScreensTest : WearScreenTest() {
    private val playerEvents = mutableListOf<WatchEpisodePlayerUiEvent>()
    private val player = WatchEpisodePlayerUiState.Player(
        bookId = BookId.GEN,
        episodeNumber = 2,
        episodeCount = 16,
        title = "The fall",
        caption = "And that is where the story changes.",
        isPlaying = true,
        positionSeconds = 492,
        durationSeconds = 820,
        speed = 1f,
        sleepTimer = ListeningSleepTimerOption.OFF,
        isCaptionShown = true,
        isCompleted = false,
        chapterNumber = 3,
    )

    @Test
    fun `GIVEN an episode heard partway WHEN tapping its page THEN goes on with it or opens the list`() {
        // Given
        val events = mutableListOf<WatchEpisodesUiEvent>()
        setScreen {
            WearEpisodesScreen(
                uiState = WatchEpisodesUiState.Loaded(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                    title = "The fall",
                    minutes = 13,
                    kind = ContinueEpisodeKind.CONTINUE,
                ),
                onEvent = events::add,
            )
        }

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
    fun `GIVEN a series WHEN tapping a locked episode THEN opens it all the same`() {
        // Given
        val events = mutableListOf<WatchEpisodeListUiEvent>()
        val row = WatchEpisodeRowModel(
            number = 1,
            title = "In the beginning",
            minutes = 12,
            status = WatchEpisodeRowStatus.LOCKED,
        )
        setScreen {
            WearEpisodeListScreen(
                uiState = WatchEpisodeListUiState.Loaded(
                    listOf(
                        WatchEpisodeSeriesModel(
                            bookId = BookId.GEN,
                            completedCount = 2,
                            episodeCount = 16,
                            rows = listOf(row),
                        ),
                    ),
                ),
                onEvent = events::add,
            )
        }

        // When
        scrollTo("In the beginning")
        clickOn("In the beginning")

        // Then
        assertEquals(
            listOf<WatchEpisodeListUiEvent>(
                WatchEpisodeListUiEvent.OnEpisodeClick(
                    bookId = BookId.GEN,
                    row = row,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN it is drawn THEN shows where it is and its caption`() {
        // Given
        prepareScenario(player)

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("The fall").assertIsDisplayed()
        compose.onNodeWithText("And that is where the story changes.").assertIsDisplayed()
        compose.onNodeWithText("08:12 · 13:40").assertExists()
    }

    @Test
    fun `GIVEN an episode playing WHEN using its controls THEN asks for each of them`() {
        // Given
        prepareScenario(player)

        // When
        listOf("Back 10 seconds", "Pause", "Forward 10 seconds").forEach { description ->
            compose.onNodeWithContentDescription(description).performClick()
        }
        scrollTo("Read Genesis 3")
        clickOn("Read Genesis 3")

        // Then
        assertEquals(
            listOf(
                WatchEpisodePlayerUiEvent.OnSkipBackwardClick,
                WatchEpisodePlayerUiEvent.OnPlayPauseClick,
                WatchEpisodePlayerUiEvent.OnSkipForwardClick,
                WatchEpisodePlayerUiEvent.OnReadChapterClick,
            ),
            playerEvents,
        )
    }

    @Test
    fun `GIVEN the next episode about to start WHEN tapping its actions THEN cancels it or plays it now`() {
        // Given
        prepareScenario(
            WatchEpisodePlayerUiState.Finished(
                nextEpisode = WatchNextEpisodeModel(
                    number = 3,
                    title = "The flood",
                ),
                countdownSeconds = 5,
            ),
        )

        // When
        scrollTo("Cancel")
        clickOn("Cancel")
        clickOn("Listen now")

        // Then
        assertEquals(
            listOf(
                WatchEpisodePlayerUiEvent.OnCountdownCancelClick,
                WatchEpisodePlayerUiEvent.OnNextClick,
            ),
            playerEvents,
        )
    }

    @Test
    fun `GIVEN a Pro episode WHEN tapping its button THEN asks to subscribe on the phone`() {
        // Given
        prepareScenario(WatchEpisodePlayerUiState.Locked)

        // When
        clickOn("Open on phone")

        // Then
        assertEquals(listOf<WatchEpisodePlayerUiEvent>(WatchEpisodePlayerUiEvent.OnOpenOnPhoneClick), playerEvents)
    }

    private fun prepareScenario(state: WatchEpisodePlayerUiState) {
        setScreen {
            WearEpisodePlayerScreen(
                uiState = state,
                onEvent = playerEvents::add,
            )
        }
    }
}
