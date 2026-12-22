package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class EpisodePlayerUiEventTest {
    @Test
    fun `GIVEN a preset speed change WHEN reading its analytics THEN tracks the speed and the preset source`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSpeedChange(
            speed = 1.25f,
            source = EpisodeSpeedChangeSource.PRESET,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            EventAnalytics.Track.Automatic(
                name = "episode_player_speed_changed",
                params = mapOf(
                    "speed" to 1.25,
                    "source" to "preset",
                ),
            ),
            analytics,
        )
    }

    @Test
    fun `GIVEN a step speed change WHEN reading its analytics THEN tracks the step source`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSpeedChange(
            speed = 1.5f,
            source = EpisodeSpeedChangeSource.STEP,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals("step", automaticParams(analytics)["source"])
    }

    @Test
    fun `GIVEN a slider speed change WHEN reading its analytics THEN tracks the slider source`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSpeedChange(
            speed = 0.5f,
            source = EpisodeSpeedChangeSource.SLIDER,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals("slider", automaticParams(analytics)["source"])
    }

    @Test
    fun `GIVEN a speed between two steps WHEN reading its analytics THEN tracks the nearest step`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSpeedChange(
            speed = 1.33f,
            source = EpisodeSpeedChangeSource.SLIDER,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(1.35, automaticParams(analytics)["speed"])
    }

    @Test
    fun `GIVEN a speed above the range WHEN reading its analytics THEN tracks the fastest speed`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSpeedChange(
            speed = 3f,
            source = EpisodeSpeedChangeSource.STEP,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(2.0, automaticParams(analytics)["speed"])
    }

    @Test
    fun `GIVEN a speed below the range WHEN reading its analytics THEN tracks the slowest speed`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSpeedChange(
            speed = 0.1f,
            source = EpisodeSpeedChangeSource.STEP,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(0.25, automaticParams(analytics)["speed"])
    }

    @Test
    fun `GIVEN a link copied at the position WHEN reading its analytics THEN tracks the book the episode and how`() {
        // Given
        val event = EpisodePlayerUiEvent.OnLinkShare(
            bookId = BookId.FIRST_SA,
            episodeNumber = 2,
            method = EpisodeLinkShareMethod.CLIPBOARD,
            source = EpisodeLinkShareSource.CONTEXT_MENU,
            hasStartTime = true,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            EventAnalytics.Track.Automatic(
                name = "episode_link_shared",
                params = mapOf(
                    "book_id" to "first_sa",
                    "episode_number" to 2,
                    "source" to "context_menu",
                    "type" to "copy",
                    "has_start_time" to true,
                ),
            ),
            analytics,
        )
    }

    @Test
    fun `GIVEN a skip forward by a key WHEN reading its analytics THEN tracks it as the skip forward button`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSkipBy(
            seconds = 5,
            isRepeat = false,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(controlClicked("skip_forward"), analytics)
    }

    @Test
    fun `GIVEN a skip backward by a key WHEN reading its analytics THEN tracks it as the skip backward button`() {
        // Given
        val event = EpisodePlayerUiEvent.OnSkipBy(
            seconds = -10,
            isRepeat = false,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(controlClicked("skip_backward"), analytics)
    }

    @Test
    fun `GIVEN the repeats of a held skip key WHEN reading their analytics THEN tracks none`() {
        // Given
        val events = listOf(-5, 5).map { seconds ->
            EpisodePlayerUiEvent.OnSkipBy(
                seconds = seconds,
                isRepeat = true,
            )
        }

        // When
        val analytics = events.map { event -> event.analytics }

        // Then
        assertEquals(
            listOf<EventAnalytics>(EventAnalytics.NotTracked, EventAnalytics.NotTracked),
            analytics,
        )
    }

    @Test
    fun `GIVEN a shortcut and a percent key WHEN reading their analytics THEN the shortcut event is tracked by hand`() {
        // Given
        val events = listOf(
            EpisodePlayerUiEvent.OnShortcutPress(
                shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
                isRepeat = false,
            ),
            EpisodePlayerUiEvent.OnShortcutPercentPress(percent = 30),
        )

        // When
        val analytics = events.map { event -> event.analytics }

        // Then
        val shortcutUsed = EventAnalytics.Track.Manual("episode_player_shortcut_used")
        assertEquals(listOf<EventAnalytics>(shortcutUsed, shortcutUsed), analytics)
    }

    private fun controlClicked(control: String): EventAnalytics = EventAnalytics.Track.Automatic(
        name = "episode_player_control_clicked",
        params = mapOf("control" to control),
    )

    private fun automaticParams(analytics: EventAnalytics): Map<String, Any> =
        assertIs<EventAnalytics.Track.Automatic>(analytics).params
}
