package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePlayerUiEventTest {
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
                name = AnalyticsEventNames.EPISODE_LINK_SHARED,
                params = mapOf(
                    AnalyticsParams.BOOK_ID to "first_sa",
                    AnalyticsParams.EPISODE_NUMBER to 2,
                    AnalyticsParams.SOURCE to "context_menu",
                    AnalyticsParams.TYPE to "copy",
                    AnalyticsParams.HAS_START_TIME to true,
                ),
            ),
            analytics,
        )
    }
}
