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

    private fun automaticParams(analytics: EventAnalytics): Map<String, Any> =
        assertIs<EventAnalytics.Track.Automatic>(analytics).params
}
