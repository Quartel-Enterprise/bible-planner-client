package com.quare.bibleplanner.wear.episodes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowModel
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowStatus
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.wear.COVER_URL
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.resetCover
import com.quare.bibleplanner.wear.setCover
import org.junit.Test
import kotlin.test.AfterTest
import kotlin.test.assertEquals

class WearEpisodeListScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchEpisodeListUiEvent>()

    @AfterTest
    fun tearDown() {
        resetCover()
    }

    @Test
    fun `GIVEN a series WHEN tapping a locked episode THEN opens it all the same`() {
        // Given
        val row = WatchEpisodeRowModel(
            number = 1,
            title = "In the beginning",
            minutes = 12,
            status = WatchEpisodeRowStatus.LOCKED,
        )
        prepareScenario(
            WatchEpisodeListUiState.Loaded(
                listOf(
                    WatchEpisodeSeriesModel(
                        bookId = BookId.GEN,
                        coverUrl = null,
                        completedCount = 2,
                        episodeCount = 16,
                        rows = listOf(row),
                    ),
                ),
            ),
        )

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
    fun `GIVEN a series with an introduction WHEN it is drawn THEN calls only that one by its name`() {
        // Given
        prepareScenario(
            WatchEpisodeListUiState.Loaded(
                listOf(
                    WatchEpisodeSeriesModel(
                        bookId = BookId.GEN,
                        coverUrl = null,
                        completedCount = 1,
                        episodeCount = 16,
                        rows = listOf(
                            WatchEpisodeRowModel(
                                number = 0,
                                title = "Before We Begin",
                                minutes = 4,
                                status = WatchEpisodeRowStatus.COMPLETED,
                            ),
                            WatchEpisodeRowModel(
                                number = 1,
                                title = "In the Beginning",
                                minutes = 13,
                                status = WatchEpisodeRowStatus.TO_LISTEN,
                            ),
                        ),
                    ),
                ),
            ),
        )

        // When
        scrollTo("Introduction · 4 min")

        // Then
        compose.onNodeWithText("Introduction · 4 min").assertIsDisplayed()
        scrollTo("Ep. 1 · 13 min")
        compose.onNodeWithText("Ep. 1 · 13 min").assertIsDisplayed()
    }

    @Test
    fun `GIVEN a series cover that fails to download WHEN it is drawn THEN shows the header with its text alone`() {
        // Given
        setCover(null)
        prepareScenario(
            WatchEpisodeListUiState.Loaded(
                listOf(
                    WatchEpisodeSeriesModel(
                        bookId = BookId.GEN,
                        coverUrl = COVER_URL,
                        completedCount = 2,
                        episodeCount = 16,
                        rows = emptyList(),
                    ),
                ),
            ),
        )

        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen("Genesis")
        compose.onNodeWithText("2 of 16 completed").assertIsDisplayed()
    }

    private fun prepareScenario(state: WatchEpisodeListUiState) {
        setScreen {
            WearEpisodeListScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }
}
