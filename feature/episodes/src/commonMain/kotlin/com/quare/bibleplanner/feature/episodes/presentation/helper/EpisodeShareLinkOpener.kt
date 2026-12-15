package com.quare.bibleplanner.feature.episodes.presentation.helper

import bibleplanner.feature.episodes.generated.resources.Res
import bibleplanner.feature.episodes.generated.resources.episode_link_unavailable
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkOutcome
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkParseResult
import com.quare.bibleplanner.ui.utils.toSnackbarMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the native apps' way into an episode's share link (Android's App Link, the iPhone's and the Mac's universal
 * link), at launch and while the app runs. Under the same access rules as a tap: an episode the person can play starts
 * at the link's point and in its audio and opens its player; a Pro one for a free or signed-out person opens the paywall
 * (under the login warning when signed out); one that doesn't exist or isn't published shows the Episodes tab with a
 * message, and a series that couldn't load shows the Episodes tab, which says so itself.
 */
class EpisodeShareLinkOpener internal constructor(
    private val parser: EpisodeShareLinkParser,
    private val applicationScope: ApplicationScope,
    private val observeBookSeries: ObserveBookSeries,
    private val observeIsProUser: ObserveIsProUser,
    private val localeObserver: EpisodeLocaleObserver,
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val playbackController: EpisodePlaybackController,
    private val navigator: Navigator,
    private val mainTabRequests: MainTabRequests,
    private val appSnackbarController: AppSnackbarController,
    private val trackEvent: TrackEvent,
) {
    // Why: true when the address is an episode link, which this opens, so the platform hands it to nothing else.
    fun open(url: String): Boolean {
        val result = parser.parse(url)
        if (result == EpisodeShareLinkParseResult.NotEpisodeLink) return false
        // Why: on the main thread, as the player's controller and the screens expect, at launch as while running.
        applicationScope.launch(Dispatchers.Main) {
            if (result is EpisodeShareLinkParseResult.Valid) open(result.link) else showUnavailable(link = null)
        }
        return true
    }

    private suspend fun open(link: EpisodeShareLinkModel) {
        val bookSeries = observeBookSeries(link.bookId).first { series -> series != BookSeriesModel.Loading }
        if (bookSeries == BookSeriesModel.Failed) {
            showEpisodesTab()
            track(
                link = link,
                outcome = EpisodeShareLinkOutcome.FAILED,
            )
            return
        }
        val episode = (bookSeries as? BookSeriesModel.Loaded)
            ?.seriesProgress
            ?.series
            ?.episodes
            ?.find { candidate -> candidate.number == link.episodeNumber }
        if (episode == null) {
            showUnavailable(link)
            return
        }
        // Why: only a Pro episode waits for the subscription; the free introduction opens for everyone.
        val isPro = episode.isFree || observeIsProUser().first()
        if (!accessGate.requestAccess(
                bookId = link.bookId,
                episode = episode,
                isPro = isPro,
            )
        ) {
            track(
                link = link,
                outcome = EpisodeShareLinkOutcome.LOCKED,
            )
            return
        }
        val position = link.startSeconds?.takeIf { seconds -> seconds > 0 }?.seconds
        val session = playbackController.state.value.session
        // Why: an episode already loaded to go on keeps its language and only moves to the link's point within its take.
        if (session != null && playbackStarter.isLoaded(link.bookId, episode)) {
            position?.takeIf { linkPosition -> linkPosition < session.duration }?.let(playbackController::seekTo)
        } else {
            val locale = localeObserver.observeLocale().first()
            playbackStarter.startAt(
                bookId = link.bookId,
                seriesTitle = locale.bookNames[link.bookId] ?: link.bookId.name,
                episode = episode,
                appLanguage = locale.language,
                preferredLanguage = link.language,
                position = position,
            )
        }
        navigator.navigateOrPopTo(
            EpisodePlayerNavRoute(
                bookId = link.bookId.name,
                episodeNumber = episode.number,
            ),
        )
        track(
            link = link,
            outcome = EpisodeShareLinkOutcome.PLAYED,
        )
    }

    /*
     * Why: a screen opened over the main one (a player, a reader) would hide the tab switch and its message, so the
     * stack goes back to the main screen first.
     */
    private fun showEpisodesTab() {
        navigator.navigateOrPopTo(MainNavRoute)
        mainTabRequests.request(MainNavRouteDestination.Episodes)
    }

    private suspend fun showUnavailable(link: EpisodeShareLinkModel?) {
        track(
            link = link,
            outcome = EpisodeShareLinkOutcome.UNAVAILABLE,
        )
        showEpisodesTab()
        appSnackbarController.showWhenWatched(
            Res.string.episode_link_unavailable.toSnackbarMessage(isDismissible = true),
        )
    }

    private fun track(
        link: EpisodeShareLinkModel?,
        outcome: EpisodeShareLinkOutcome,
    ) {
        trackEvent(
            name = AnalyticsEventNames.EPISODE_LINK_OPENED,
            params = buildMap {
                put(AnalyticsParams.RESULT, outcome.analyticsValue)
                link?.let { opened ->
                    put(AnalyticsParams.BOOK_ID, opened.bookId.name.lowercase())
                    put(AnalyticsParams.EPISODE_NUMBER, opened.episodeNumber)
                }
            },
        )
    }
}
