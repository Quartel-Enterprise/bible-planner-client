package com.quare.bibleplanner.wear.episodes

import androidx.compose.ui.test.onNodeWithText
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.playingChapter
import org.junit.Test
import kotlin.test.assertEquals

class WearEpisodesScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchEpisodesUiEvent>()
    private var nowPlayingClicks = 0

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

    @Test
    fun `GIVEN a chapter playing and the largest text WHEN tapping its name THEN asks for its player`() {
        // Given
        prepareScenario(
            state = WatchEpisodesUiState.Loaded(
                bookId = BookId.EXO,
                episodeNumber = 9,
                title = "The Book of the Covenant",
                minutes = 12,
                kind = ContinueEpisodeKind.START,
            ),
            nowPlaying = playingChapter(),
            fontScale = LARGEST_FONT_SCALE,
        )

        // When
        clickOn("Genesis 3")

        // Then
        assertEquals(1, nowPlayingClicks)
        assertKeepsItsText("Listen")
    }

    @Test
    fun `GIVEN no connection for the episodes WHEN a chapter is playing THEN still offers its player`() {
        // Given
        prepareScenario(
            state = WatchEpisodesUiState.Unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION),
            nowPlaying = playingChapter(),
            fontScale = LARGEST_FONT_SCALE,
        )

        // When
        clickOn("Genesis 3")

        // Then
        assertEquals(1, nowPlayingClicks)
        assertKeepsItsText("Try again")
    }

    private fun prepareScenario(
        state: WatchEpisodesUiState,
        nowPlaying: WatchNowPlayingModel? = null,
        fontScale: Float = 1f,
    ) {
        setScreen(fontScale) {
            WearEpisodesScreen(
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
