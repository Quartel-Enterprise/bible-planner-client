package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel

// Why: a reference tapped in the player opens the reader on it; one that can't be read is still counted as tapped.
internal class EpisodePlayerReferenceOpener(
    private val referenceRouteFinder: EpisodeReferenceRouteFinder,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) {
    suspend fun open(
        reference: String,
        input: EpisodePlayerInputModel?,
    ) {
        val readRoute = referenceRouteFinder.findRouteOrNull(
            reference = reference,
            bookNames = input
                ?.locale
                ?.bookNames
                .orEmpty(),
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
