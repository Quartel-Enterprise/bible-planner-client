package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel

// Why: every screen that plays an episode checks its lock first, so a Pro episode opens the paywall instead.
internal class EpisodePlaybackRequester(
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val continueSelector: ContinueEpisodeSelector,
    private val trackEvent: TrackEvent,
) {
    // Why: true only when a new episode started, so a screen knows to watch it for a failure to play.
    suspend fun requestPlayback(
        bookId: BookId,
        episode: EpisodeModel,
        isPro: Boolean,
        locale: EpisodeLocaleModel,
        preferredLanguage: Language?,
    ): Boolean {
        val isAllowed = accessGate.requestAccess(
            bookId = bookId,
            episode = episode,
            isPro = isPro,
        )
        return isAllowed && playbackStarter.start(
            bookId = bookId,
            seriesTitle = locale.bookNames[bookId] ?: bookId.name,
            episode = episode,
            appLanguage = locale.language,
            preferredLanguage = preferredLanguage,
        )
    }

    // Why: the episode that started, null when none did (locked, toggled or nothing to continue).
    suspend fun requestContinuePlayback(
        seriesProgress: List<EpisodeSeriesProgressModel>,
        isPro: Boolean,
        locale: EpisodeLocaleModel,
        source: String,
    ): ContinueEpisodeModel? {
        val continueEpisode = continueSelector.findContinueEpisodeOrNull(seriesProgress) ?: return null
        trackEvent(
            name = AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to continueEpisode.bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to continueEpisode.episode.number,
                AnalyticsParams.SOURCE to source,
            ),
        )
        val isStarted = requestPlayback(
            bookId = continueEpisode.bookId,
            episode = continueEpisode.episode,
            isPro = isPro,
            locale = locale,
            preferredLanguage = continueEpisode.language,
        )
        return continueEpisode.takeIf { isStarted }
    }
}
