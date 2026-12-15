package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

// Why: a reference tapped in the player opens the reader on it; one that can't be read is still counted as tapped.
internal class EpisodePlayerReferenceOpener(
    private val referenceRouteFinder: EpisodeReferenceRouteFinder,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) {
    suspend fun open(
        reference: String,
        bookNames: Map<BookId, String>,
    ) {
        val readRoute = referenceRouteFinder.findRouteOrNull(
            reference = reference,
            bookNames = bookNames,
        )
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED,
            params = readRoute
                ?.let { safeRoute ->
                    mapOf(
                        AnalyticsParams.BOOK_ID to safeRoute.bookId.lowercase(),
                        AnalyticsParams.CHAPTER_NUMBER to safeRoute.chapterNumber,
                    )
                }.orEmpty(),
        )
        readRoute?.let(navigator::navigate)
    }
}
