package com.quare.bibleplanner.feature.episodes.presentation.helper

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeListened
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeNotListened
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching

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
        suspendRunCatching {
            markEpisodeListened(
                bookId = bookId,
                episode = episodeNumber,
                language = language,
            )
        }.onSuccess {
            track(
                bookId = bookId,
                episodeNumber = episodeNumber,
                isListened = true,
            )
        }.onFailure { throwable ->
            Logger.e { "Could not mark episode $episodeNumber as listened: ${throwable.message}" }
        }
    }

    suspend fun markNotListened(
        bookId: BookId,
        episodeNumber: Int,
    ) {
        suspendRunCatching {
            markEpisodeNotListened(
                bookId = bookId,
                episode = episodeNumber,
            )
        }.onSuccess {
            track(
                bookId = bookId,
                episodeNumber = episodeNumber,
                isListened = false,
            )
        }.onFailure { throwable ->
            Logger.e { "Could not mark episode $episodeNumber as not listened: ${throwable.message}" }
        }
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
