package com.quare.bibleplanner.wear.episodes

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowModel
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeRowStatus
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.wear.WearScreenTest
import org.junit.Test
import kotlin.test.assertEquals

class WearEpisodeListScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchEpisodeListUiEvent>()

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

    private fun prepareScenario(state: WatchEpisodeListUiState) {
        setScreen {
            WearEpisodeListScreen(
                uiState = state,
                onEvent = events::add,
            )
        }
    }
}
