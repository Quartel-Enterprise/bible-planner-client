package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.FakeEpisodePlaybackController
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePictureInPictureControl
import com.quare.bibleplanner.feature.episodes.session
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class EpisodePlayerPlaybackControlsTest {
    private lateinit var controls: EpisodePlayerPlaybackControls
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private var nextPlays = 0

    @BeforeTest
    fun setUp() {
        controller = FakeEpisodePlaybackController()
        trackedEvents = mutableListOf()
        nextPlays = 0
        controls = EpisodePlayerPlaybackControls(
            playbackController = controller,
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN the episode playing WHEN tapping play pause THEN tracks a pause and toggles the player`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        controls.onPlayPauseClick(session)

        // Then
        assertEquals(
            listOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED to mapOf<String, Any>("control" to "pause")),
            trackedEvents,
        )
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode paused WHEN tapping play pause THEN tracks a play and toggles the player`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PAUSED)

        // When
        controls.onPlayPauseClick(session)

        // Then
        assertEquals(
            listOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED to mapOf<String, Any>("control" to "play")),
            trackedEvents,
        )
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN no session of the episode WHEN tapping play pause THEN neither tracks nor toggles anything`() {
        // Given
        val session: EpisodePlaybackSessionModel? = null

        // When
        controls.onPlayPauseClick(session)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing WHEN entering Picture in Picture THEN tracks it with its book and number only`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        controls.onPictureInPictureChange(
            isActive = true,
            isDismissed = false,
            session = session,
            bookId = BookId.GEN,
            episodeNumber = 3,
        )

        // Then
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODE_PIP_ENTERED to mapOf<String, Any>(
                    "book_id" to "gen",
                    "episode_number" to 3,
                ),
            ),
            trackedEvents,
        )
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing WHEN the window is closed THEN pauses it and tracks nothing`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        controls.onPictureInPictureChange(
            isActive = false,
            isDismissed = true,
            session = session,
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // Then
        assertEquals(1, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode paused WHEN the window is closed THEN does not toggle it`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PAUSED)

        // When
        controls.onPictureInPictureChange(
            isActive = false,
            isDismissed = true,
            session = session,
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // Then
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN no session of the episode WHEN the window is closed THEN does not toggle anything`() {
        // Given
        val session: EpisodePlaybackSessionModel? = null

        // When
        controls.onPictureInPictureChange(
            isActive = false,
            isDismissed = true,
            session = session,
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // Then
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode playing WHEN the window expands back to the page THEN changes and tracks nothing`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        controls.onPictureInPictureChange(
            isActive = false,
            isDismissed = false,
            session = session,
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // Then
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode paused WHEN tapping play pause in the window THEN tracks a play and toggles the player`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PAUSED)

        // When
        clickControl(
            control = EpisodePictureInPictureControl.PLAY_PAUSE,
            session = session,
        )

        // Then
        assertEquals(listOf(pipControlEvent("play")), trackedEvents)
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing WHEN tapping play pause in the window THEN tracks a pause and toggles the player`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        clickControl(
            control = EpisodePictureInPictureControl.PLAY_PAUSE,
            session = session,
        )

        // Then
        assertEquals(listOf(pipControlEvent("pause")), trackedEvents)
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing WHEN skipping backward in the window THEN tracks it and skips backward`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        clickControl(
            control = EpisodePictureInPictureControl.SKIP_BACKWARD,
            session = session,
        )

        // Then
        assertEquals(listOf(pipControlEvent("skip_backward")), trackedEvents)
        assertEquals(1, controller.skipBackwardCount)
        assertEquals(0, controller.skipForwardCount)
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing WHEN skipping forward in the window THEN tracks it and skips forward`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        clickControl(
            control = EpisodePictureInPictureControl.SKIP_FORWARD,
            session = session,
        )

        // Then
        assertEquals(listOf(pipControlEvent("skip_forward")), trackedEvents)
        assertEquals(1, controller.skipForwardCount)
        assertEquals(0, controller.skipBackwardCount)
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing WHEN tapping next in the window THEN tracks it and plays the next one`() {
        // Given
        val session = genesisSession(EpisodePlaybackStatusModel.PLAYING)

        // When
        clickControl(
            control = EpisodePictureInPictureControl.NEXT,
            session = session,
        )

        // Then
        assertEquals(listOf(pipControlEvent("next")), trackedEvents)
        assertEquals(1, nextPlays)
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN no session of the episode WHEN tapping any control in the window THEN neither tracks nor acts`() {
        // Given
        val session: EpisodePlaybackSessionModel? = null

        // When
        EpisodePictureInPictureControl.entries.forEach { control ->
            clickControl(
                control = control,
                session = session,
            )
        }

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertEquals(0, nextPlays)
        assertEquals(0, controller.toggleCount)
        assertEquals(0, controller.skipBackwardCount)
        assertEquals(0, controller.skipForwardCount)
    }

    private fun clickControl(
        control: EpisodePictureInPictureControl,
        session: EpisodePlaybackSessionModel?,
    ) {
        controls.onPictureInPictureControlClick(
            control = control,
            session = session,
            playNext = { nextPlays++ },
        )
    }

    private fun pipControlEvent(control: String): Pair<String, Map<String, Any>> =
        AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED to mapOf("control" to control)

    private fun genesisSession(status: EpisodePlaybackStatusModel): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = 1,
        status = status,
    )
}
