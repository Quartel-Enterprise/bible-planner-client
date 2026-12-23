package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.episode.IsEpisodePlayerScreenAvailable
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel

// Why: every screen that plays an episode checks its lock first, so a Pro episode opens the paywall, not the player.
internal class EpisodePlaybackRequester(
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val continueSelector: ContinueEpisodeSelector,
    private val navigator: Navigator,
    private val isPlayerScreenAvailable: IsEpisodePlayerScreenAvailable,
    private val trackEvent: TrackEvent,
) {
    /*
     * Why: true when the episode plays where the screen is, so the screen watches it for a failure to play; false
     * when nothing plays or its player opened, which shows a failure itself.
     */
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
        val isInPlayer = isAllowed && playbackStarter.start(
            bookId = bookId,
            seriesTitle = locale.bookNames[bookId] ?: bookId.name,
            episode = episode,
            appLanguage = locale.language,
            preferredLanguage = preferredLanguage,
        )
        if (!isInPlayer || !isPlayerScreenAvailable()) return isInPlayer
        // Why: a player already in the back stack (under the reader it opened) is shown again rather than ignored.
        navigator.navigateOrPopTo(
            EpisodePlayerNavRoute(
                bookId = bookId.name,
                episodeNumber = episode.number,
            ),
        )
        return false
    }

    /*
     * Why: the episode to watch for a failure, null when none plays here (locked, nothing, or its player opened).
     * isPro may wait for the store, so only a Pro episode asks it, after the click was counted.
     */
    suspend fun requestContinuePlayback(
        seriesProgress: List<EpisodeSeriesProgressModel>,
        isPro: suspend () -> Boolean,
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
            isPro = !continueEpisode.episode.isFree && isPro(),
            locale = locale,
            preferredLanguage = continueEpisode.language,
        )
        return continueEpisode.takeIf { isStarted }
    }
}
