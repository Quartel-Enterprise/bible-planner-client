package com.quare.bibleplanner.feature.episodes.presentation.helper

import bibleplanner.feature.episodes.generated.strings.BundledStrings
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.AwaitSessionRestored
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkOutcome
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkParseResult
import com.quare.bibleplanner.feature.episodes.presentation.model.getBookName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
    private val awaitSessionRestored: AwaitSessionRestored,
    private val localeObserver: EpisodeLocaleObserver,
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val navigator: Navigator,
    private val appBackStack: AppBackStack,
    private val mainTabRequests: MainTabRequests,
    private val appSnackbarController: AppSnackbarController,
    private val trackEvent: TrackEvent,
) {
    private val accessWait = 10.seconds
    private val lateProWait = 30.seconds
    private var openJob: Job? = null

    // Why: true when the address is an episode link, which this opens, so the platform hands it to nothing else.
    fun open(url: String): Boolean {
        val result = parser.parse(url)
        if (result == EpisodeShareLinkParseResult.NotEpisodeLink) return false
        // Why: on the main thread, as the player's controller and the screens expect, at launch as while running.
        // Why: a newer link replaces an older one still waiting for its series, which would otherwise open over it.
        openJob?.cancel()
        openJob = applicationScope.launch(Dispatchers.Main) {
            if (result is EpisodeShareLinkParseResult.Valid) open(result.link) else showUnavailable(link = null)
        }
        return true
    }

    private suspend fun open(link: EpisodeShareLinkModel) {
        val bookSeries = observeBookSeries(link.bookId).first { series -> series != BookSeriesModel.Loading }
        if (bookSeries is BookSeriesModel.Failed) {
            track(
                link = link,
                outcome = EpisodeShareLinkOutcome.FAILED,
            )
            showEpisodesTab()
            if (bookSeries.failure == EpisodeFailureModel.APP_CHECK_REJECTED) {
                showMessage(
                    key = APP_CHECK_FAILED_MESSAGE_KEY,
                    text = BundledStrings.episode_link_app_check_failed,
                )
            } else {
                showMessage(
                    key = FAILED_MESSAGE_KEY,
                    text = BundledStrings.episode_link_failed,
                )
            }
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
        val isPro = episode.isFree || isProUser()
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
            if (!isProArrivingLate()) return
            navigator.navigateBackFrom(PaywallNavRoute(PaywallEntrySource.EPISODES))
        }
        val position = link.startSeconds?.takeIf { seconds -> seconds > 0 }?.seconds
        val locale = localeObserver.observeLocale().first()
        val isStarted = playbackStarter.startFromLink(
            bookId = link.bookId,
            seriesTitle = locale.getBookName(link.bookId),
            episode = episode,
            appLanguage = locale.language,
            preferredLanguage = link.language,
            position = link.startSeconds?.takeIf { seconds -> seconds > 0 }?.seconds,
        )
        // Why: an episode with no take to play has nothing for its player to show, as one missing from the series.
        if (!isStarted) {
            showUnavailable(link)
            return
        }
        /*
         * Why: a player of this book already in the back stack is shown again rather than pushed twice. It draws whichever
         * episode of its book plays, so its route may still name the episode it was opened with.
         */
        val bookId = link.bookId.name
        val openPlayer = appBackStack.entries.value
            .filterIsInstance<EpisodePlayerNavRoute>()
            .lastOrNull { route -> route.bookId == bookId }
        navigator.navigateOrPopTo(
            openPlayer ?: EpisodePlayerNavRoute(
                bookId = bookId,
                episodeNumber = episode.number,
            ),
        )
        track(
            link = link,
            outcome = EpisodeShareLinkOutcome.PLAYED,
        )
    }

    /*
     * Why: only a Pro episode waits for the subscription, and at launch the saved session first, or a signed-in Pro
     * person would read as signed out. A store that never answers counts as free, as a locked row does, rather than
     * opening the episode minutes later.
     */
    private suspend fun isProUser(): Boolean = withTimeoutOrNull(accessWait) {
        awaitSessionRestored()
        observeIsProUser().first()
    } ?: false

    /*
     * Why: a signed-in person's Pro status can come after the store's first answer (the billing user still syncing), or
     * the person buys Pro on the paywall the link opened: either way the episode then opens, as on the web, for a while.
     */
    private suspend fun isProArrivingLate(): Boolean = withTimeoutOrNull(lateProWait) {
        observeIsProUser().firstOrNull { isPro -> isPro }
    } == true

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
        showMessage(
            key = UNAVAILABLE_MESSAGE_KEY,
            text = BundledStrings.episode_link_unavailable,
        )
    }

    private suspend fun showMessage(
        key: String,
        text: BundledString,
    ) {
        appSnackbarController.showWhenWatched(
            AppSnackbarMessage.Resource(
                key = key,
                loadText = { text.read() },
                isDismissible = true,
            ),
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

    private companion object {
        const val UNAVAILABLE_MESSAGE_KEY = "episode_link_unavailable"
        const val FAILED_MESSAGE_KEY = "episode_link_failed"
        const val APP_CHECK_FAILED_MESSAGE_KEY = "episode_link_app_check_failed"
    }
}
