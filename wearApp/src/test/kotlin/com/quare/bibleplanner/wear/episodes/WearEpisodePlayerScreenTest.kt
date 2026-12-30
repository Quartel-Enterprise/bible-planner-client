package com.quare.bibleplanner.wear.episodes

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.graphics.createBitmap
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchNextEpisodeModel
import com.quare.bibleplanner.wear.COVER_URL
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.resetCover
import com.quare.bibleplanner.wear.setCover
import org.junit.Test
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WearEpisodePlayerScreenTest : WearScreenTest() {
    private val events = mutableListOf<WatchEpisodePlayerUiEvent>()
    private val player = WatchEpisodePlayerUiState.Player(
        bookId = BookId.GEN,
        episodeNumber = 2,
        episodeCount = 16,
        title = "The fall",
        coverUrl = null,
        caption = "And that is where the story changes.",
        isPlaying = true,
        positionSeconds = 492,
        durationSeconds = 820,
        progress = 0.6f,
        speed = 1f,
        sleepTimer = ListeningSleepTimerOption.OFF,
        isCaptionShown = true,
        isCompleted = false,
        chapterNumber = 3,
        nextEpisode = WatchNextEpisodeModel(
            number = 3,
            title = "The flood",
        ),
        outputDevice = WatchAudioDeviceModel(
            name = "Galaxy Buds",
            isWatchSpeaker = false,
        ),
    )

    @AfterTest
    fun tearDown() {
        resetCover()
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
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
    }

    @Test
    fun `GIVEN an episode playing WHEN using its controls THEN asks for each of them`() {
        // Given
        prepareScenario(player)

        // When
        listOf("Back 10 seconds", "Pause", "Forward 10 seconds").forEach { description ->
            compose.onNodeWithContentDescription(description).performClick()
        }
        tap("More options")
        scrollTo("Read Genesis 3")
        clickOn("Read Genesis 3")

        // Then
        compose.onNodeWithText("Read Genesis 3").assertDoesNotExist()
        assertEquals(
            listOf(
                WatchEpisodePlayerUiEvent.OnSkipBackwardClick,
                WatchEpisodePlayerUiEvent.OnPlayPauseClick,
                WatchEpisodePlayerUiEvent.OnSkipForwardClick,
                WatchEpisodePlayerUiEvent.OnReadChapterClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN an episode with a cover WHEN it is drawn THEN its caption replaces the title and all fits`() {
        // Given
        setCover(createCover())
        prepareScenario(player.copy(coverUrl = COVER_URL))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("The fall").assertDoesNotExist()
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        assertFitsRoundScreen("And that is where the story changes.")
    }

    @Test
    fun `GIVEN a long title over a cover WHEN it is drawn THEN it fits the screen above the controls`() {
        // Given
        val title = "From prison to the palace"
        setCover(createCover())
        prepareScenario(
            player.copy(
                title = title,
                coverUrl = COVER_URL,
                isCaptionShown = false,
            ),
        )

        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen(title)
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
    }

    @Test
    fun `GIVEN a cover that fails to download WHEN it is drawn THEN shows the player with its text alone`() {
        // Given
        setCover(null)
        prepareScenario(player.copy(coverUrl = COVER_URL))

        // When
        compose.waitForIdle()

        // Then
        compose.onNodeWithText("The fall").assertIsDisplayed()
        compose.onNodeWithText("And that is where the story changes.").assertIsDisplayed()
    }

    @Test
    fun `GIVEN no cover and the largest text WHEN a small watch draws it THEN only what fits is above the controls`() {
        // Given
        prepareScenario(
            state = player,
            fontScale = LARGEST_FONT_SCALE,
        )

        // When
        compose.waitForIdle()

        // Then
        val controlsTop = compose
            .onNodeWithContentDescription("Pause")
            .getBoundsInRoot()
            .top
        compose.onNodeWithText("The fall").assertDoesNotExist()
        assertTrue(getBounds("And that is where the story changes.").bottom <= controlsTop)
    }

    @Test
    fun `GIVEN an episode playing on a small watch WHEN opening the options THEN they name it and offer the next`() {
        // Given
        prepareScenario(player)

        // When
        tap("More options")
        compose.onNodeWithText("Genesis · Episode 2 of 16").assertExists()
        compose.onNodeWithText("08:12 · 13:40").assertExists()
        scrollTo("The flood")
        clickOn("The flood")

        // Then
        assertEquals(listOf<WatchEpisodePlayerUiEvent>(WatchEpisodePlayerUiEvent.OnNextClick), events)
    }

    @Test
    fun `GIVEN an episode with no count WHEN opening the options THEN they say its number alone`() {
        // Given
        prepareScenario(player.copy(episodeCount = null))

        // When
        tap("More options")

        // Then
        compose.onNodeWithText("Genesis · Episode 2").assertExists()
    }

    @Test
    fun `GIVEN the introduction playing WHEN opening the options THEN they call it by its name`() {
        // Given
        prepareScenario(player.copy(episodeNumber = 0))

        // When
        tap("More options")

        // Then
        compose.onNodeWithText("Genesis · Introduction").assertIsDisplayed()
    }

    @Test
    fun `GIVEN headphones connected WHEN opening the sound THEN names them and asks to change the output`() {
        // Given
        prepareScenario(player)

        // When
        tap("Sound")
        clickOn("Galaxy Buds")

        // Then
        assertEquals(listOf<WatchEpisodePlayerUiEvent>(WatchEpisodePlayerUiEvent.OnOutputClick), events)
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
            events,
        )
    }

    @Test
    fun `GIVEN a Pro episode WHEN tapping its button THEN asks to subscribe on the phone`() {
        // Given
        prepareScenario(WatchEpisodePlayerUiState.Locked)

        // When
        clickOn("Open on phone")

        // Then
        compose.onNodeWithText("Only the introductions are free. You subscribe on your phone.").assertExists()
        assertEquals(listOf<WatchEpisodePlayerUiEvent>(WatchEpisodePlayerUiEvent.OnOpenOnPhoneClick), events)
    }

    private fun tap(description: String) {
        compose.onNodeWithContentDescription(description).performClick()
        compose.waitForIdle()
    }

    private fun createCover(): Bitmap = createBitmap(
        width = 160,
        height = 90,
    )

    private fun prepareScenario(
        state: WatchEpisodePlayerUiState,
        fontScale: Float = 1f,
    ) {
        setScreen(fontScale = fontScale) {
            WearEpisodePlayerScreen(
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
