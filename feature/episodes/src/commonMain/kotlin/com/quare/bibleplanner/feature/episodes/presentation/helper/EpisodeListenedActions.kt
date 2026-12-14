package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeListened
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeNotListened
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: a series completed by hand is celebrated like one heard to the end, and SeriesCompletionCelebrator already
 * remembers the celebration, so unmarking and marking again doesn't bring it back.
 */
internal class EpisodeListenedActions(
    private val markEpisodeListened: MarkEpisodeListened,
    private val markEpisodeNotListened: MarkEpisodeNotListened,
    private val trackEvent: TrackEvent,
) {
    suspend fun markListened(
        bookId: BookId,
        episodeNumber: Int,
        language: Language,
    ) {
        track(
            bookId = bookId,
            episodeNumber = episodeNumber,
            isListened = true,
        )
        markEpisodeListened(
            bookId = bookId,
            episode = episodeNumber,
            language = language,
        )
    }

    suspend fun markNotListened(
        bookId: BookId,
        episodeNumber: Int,
    ) {
        track(
            bookId = bookId,
            episodeNumber = episodeNumber,
            isListened = false,
        )
        markEpisodeNotListened(
            bookId = bookId,
            episode = episodeNumber,
        )
    }

    private fun track(
        bookId: BookId,
        episodeNumber: Int,
        isListened: Boolean,
    ) {
        trackEvent(
            name = AnalyticsEventNames.EPISODE_LISTENED_TOGGLED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episodeNumber,
                AnalyticsParams.IS_LISTENED to isListened,
            ),
        )
    }
}
