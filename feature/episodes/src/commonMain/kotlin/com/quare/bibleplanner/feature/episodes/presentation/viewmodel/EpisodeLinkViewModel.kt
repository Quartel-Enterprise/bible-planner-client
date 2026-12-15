package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.episodes.domain.usecase.FindEpisodeBookId
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackStarter
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkUiState
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/*
 * Why: an episode's share link (www.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<tag>) opens its player at
 * that point and in that audio, under the same access rules as a tap in the app. A Pro episode the person can't play
 * stays on the link's locked state, which opens the paywall or the free introduction; becoming Pro meanwhile (the
 * paywall bought it) opens the episode.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EpisodeLinkViewModel internal constructor(
    private val link: EpisodeLinkModel,
    private val accessGate: EpisodeAccessGate,
    private val playbackStarter: EpisodePlaybackStarter,
    private val navigator: Navigator,
    private val playbackController: EpisodePlaybackController,
    trackEvent: TrackEvent,
    findEpisodeBookId: FindEpisodeBookId,
    observeBookSeries: ObserveBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
) : TrackedViewModel<EpisodeLinkUiEvent>(trackEvent) {
    val uiState: StateFlow<EpisodeLinkUiState>
        field = MutableStateFlow<EpisodeLinkUiState>(EpisodeLinkUiState.Loading)

    // Why: the web's bridge observes the link through this, built only when it asks for it.
    val stateWatcher: FlowWatcher<EpisodeLinkUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    private val bookId: BookId? = findEpisodeBookId(link.bookSlug)
    private var input: EpisodeLinkInputModel? = null
    private val seriesRetryCount = MutableStateFlow(0)

    init {
        if (bookId == null || link.episodeNumber < 0) {
            uiState.value = EpisodeLinkUiState.Unavailable
        } else {
            observe(
                combine(
                    seriesRetryCount.flatMapLatest { observeBookSeries(bookId) },
                    localeObserver.observeLocale(),
                    // Why: a free episode, a missing one or a failed series doesn't wait for the subscription.
                    observeIsProUser().map<Boolean, Boolean?> { isPro -> isPro }.onStart { emit(null) },
                    ::EpisodeLinkInputModel,
                ),
            ) { latestInput -> onInput(bookId, latestInput) }
        }
    }

    override fun handleEvent(event: EpisodeLinkUiEvent) {
        when (event) {
            EpisodeLinkUiEvent.OnProClick -> onProClick()
            EpisodeLinkUiEvent.OnIntroClick -> onIntroClick()
            EpisodeLinkUiEvent.OnRetryClick -> retry()
        }
    }

    private fun onInput(
        bookId: BookId,
        latestInput: EpisodeLinkInputModel,
    ) {
        // Why: once its player is open, the link is done; the player follows the series from then on.
        if (uiState.value == EpisodeLinkUiState.Opened) return
        input = latestInput
        val episode = findEpisodeOrNull(latestInput)
        when {
            latestInput.bookSeries == BookSeriesModel.Loading -> uiState.value = EpisodeLinkUiState.Loading

            latestInput.bookSeries == BookSeriesModel.Failed -> uiState.value = EpisodeLinkUiState.Failed

            episode == null -> uiState.value = EpisodeLinkUiState.Unavailable

            !episode.isFree && latestInput.isPro == null -> uiState.value = EpisodeLinkUiState.Loading

            episode.isLocked(latestInput.isPro == true) -> uiState.value = toLockedState(
                bookId = bookId,
                episode = episode,
                latestInput = latestInput,
            )

            else -> openPlayer(
                bookId = bookId,
                episode = episode,
                latestInput = latestInput,
                startSeconds = link.startSeconds,
            )
        }
    }

    // Why: a series that isn't published has no episode to open, as one missing from it doesn't.
    private fun findEpisodesOrNull(latestInput: EpisodeLinkInputModel): List<EpisodeModel>? =
        (latestInput.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress?.series?.episodes

    private fun findEpisodeOrNull(latestInput: EpisodeLinkInputModel): EpisodeModel? =
        findEpisodesOrNull(latestInput)?.find { episode -> episode.number == link.episodeNumber }

    private fun findIntroOrNull(latestInput: EpisodeLinkInputModel): EpisodeModel? =
        findEpisodesOrNull(latestInput)?.find { episode -> episode.isFree }

    private fun toLockedState(
        bookId: BookId,
        episode: EpisodeModel,
        latestInput: EpisodeLinkInputModel,
    ): EpisodeLinkUiState.Locked {
        val details = link.language?.let(episode.languages::get)
            ?: episode.languages[latestInput.locale.language]
            ?: episode.languages.values.firstOrNull()
        return EpisodeLinkUiState.Locked(
            bookName = latestInput.locale.bookNames[bookId] ?: bookId.name,
            episodeNumber = episode.number,
            title = details?.title.orEmpty(),
            introEpisodeNumber = findIntroOrNull(latestInput)?.number,
        )
    }

    // Why: only a series that couldn't load is asked for again; one loading or loaded needs nothing.
    private fun retry() {
        if (uiState.value == EpisodeLinkUiState.Failed) seriesRetryCount.update { count -> count + 1 }
    }

    private fun onProClick() {
        val bookId = bookId ?: return
        val latestInput = input ?: return
        val episode = findEpisodeOrNull(latestInput) ?: return
        viewModelScope.launch {
            accessGate.requestAccess(
                bookId = bookId,
                episode = episode,
                isPro = latestInput.isPro == true,
            )
        }
    }

    private fun onIntroClick() {
        val bookId = bookId ?: return
        val latestInput = input ?: return
        val intro = findIntroOrNull(latestInput) ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to intro.number,
                AnalyticsParams.IS_LOCKED to false,
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODE_LINK,
            ),
        )
        openPlayer(
            bookId = bookId,
            episode = intro,
            latestInput = latestInput,
            startSeconds = null,
        )
    }

    /*
     * Why: the link starts its episode itself, at its point and in its language, then opens the player, which finds it
     * playing. An episode already loaded to go on (playing, paused) keeps its language and only moves to the link's
     * point, unless that point is past the end of the take it plays (made for another one).
     */
    private fun openPlayer(
        bookId: BookId,
        episode: EpisodeModel,
        latestInput: EpisodeLinkInputModel,
        startSeconds: Int?,
    ) {
        val position = startSeconds?.takeIf { seconds -> seconds > 0 }?.seconds
        val session = playbackController.state.value.session
        if (session != null && playbackStarter.isLoaded(bookId, episode)) {
            position?.takeIf { linkPosition -> linkPosition < session.duration }?.let(playbackController::seekTo)
        } else {
            playbackStarter.startAt(
                bookId = bookId,
                seriesTitle = latestInput.locale.bookNames[bookId] ?: bookId.name,
                episode = episode,
                appLanguage = latestInput.locale.language,
                preferredLanguage = link.language,
                position = position,
            )
        }
        navigator.navigate(
            EpisodePlayerNavRoute(
                bookId = bookId.name,
                episodeNumber = episode.number,
            ),
        )
        uiState.value = EpisodeLinkUiState.Opened
    }
}
