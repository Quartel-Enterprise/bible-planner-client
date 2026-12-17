package com.quare.bibleplanner.feature.episodes.presentation.helper

import bibleplanner.feature.episodes.generated.strings.BundledStrings
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.usecase.KeepEpisodeVoteForSignIn
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeVote
import com.quare.bibleplanner.core.episodes.domain.usecase.SetEpisodeVote
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.AwaitSessionRestored
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeVoteRequestModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeVoteTapModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

/*
 * Why: the thumbs under the episode's title. Tapping the chosen one clears it and the other one switches; signed out,
 * the tap opens the login and the vote is kept on the device, saved if an account signs in soon after (see
 * ApplyKeptEpisodeVote). A session whose refresh failed is still the person's: no login is offered over it (it could
 * mix two accounts' data).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlayerVoteActions(
    private val observeEpisodeVote: ObserveEpisodeVote,
    private val setEpisodeVote: SetEpisodeVote,
    private val keepEpisodeVoteForSignIn: KeepEpisodeVoteForSignIn,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val awaitSessionRestored: AwaitSessionRestored,
    private val isSignedOut: IsSignedOut,
    private val navigator: Navigator,
    private val appSnackbarController: AppSnackbarController,
    private val trackEvent: TrackEvent,
) {
    // Why: a second quick tap toggles from the first one, not from a screen that doesn't show it yet.
    private val tapsInFlight = MutableStateFlow<Map<Int, EpisodeVoteTapModel>>(emptyMap())
    private val lastTapId = MutableStateFlow(0L)

    fun observeVote(
        bookId: BookId,
        episodeNumbers: Flow<Int>,
    ): Flow<EpisodeVoteModel?> = episodeNumbers.flatMapLatest { episodeNumber ->
        observeEpisodeVote(
            bookId = bookId,
            episode = episodeNumber,
        )
    }

    // Why: the vote is for the episode on screen, in the language it plays.
    fun vote(
        scope: CoroutineScope,
        state: EpisodePlayerUiState,
        tapped: EpisodeVoteModel,
    ) {
        val shown = state as? EpisodePlayerUiState.Loaded ?: return
        val inFlight = tapsInFlight.value[shown.episodeNumber]
        val current = if (inFlight == null) shown.vote else inFlight.vote
        val request = EpisodeVoteRequestModel(
            bookId = shown.bookId,
            episodeNumber = shown.episodeNumber,
            vote = if (tapped == current) null else tapped,
            language = shown.language,
        )
        val tapId = lastTapId.updateAndGet { id -> id + 1 }
        tapsInFlight.update { taps ->
            taps + (
                request.episodeNumber to EpisodeVoteTapModel(
                    tapId = tapId,
                    vote = request.vote,
                )
            )
        }
        scope.launch {
            try {
                vote(request)
            } finally {
                tapsInFlight.update { taps ->
                    if (taps[request.episodeNumber]?.tapId == tapId) taps - request.episodeNumber else taps
                }
            }
        }
    }

    private suspend fun vote(request: EpisodeVoteRequestModel) {
        // Why: at launch the saved session loads after the page; a signed-in tap then isn't taken for a signed-out one.
        awaitSessionRestored()
        val isLoggedIn = getAuthenticatedUserId() != null
        trackEvent(
            name = AnalyticsEventNames.EPISODE_VOTED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to request.bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to request.episodeNumber,
                AnalyticsParams.VOTE to (request.vote?.name?.lowercase() ?: NO_VOTE),
                AnalyticsParams.IS_LOGGED_IN to isLoggedIn,
            ),
        )
        when {
            isLoggedIn -> save(request)

            isSignedOut() -> {
                keepEpisodeVoteForSignIn(
                    bookId = request.bookId,
                    episode = request.episodeNumber,
                    vote = request.vote,
                    language = request.language,
                )
                navigator.navigate(LoginNavRoute(notifyResultViaSnackbar = true))
            }

            else -> showFailure()
        }
    }

    // Why: the vote shows at once and goes back if the server refuses it, which the message then explains.
    private suspend fun save(request: EpisodeVoteRequestModel) {
        val isSaved = setEpisodeVote(
            bookId = request.bookId,
            episode = request.episodeNumber,
            vote = request.vote,
            language = request.language,
        )
        if (!isSaved) showFailure()
    }

    private fun showFailure() {
        appSnackbarController.show(
            AppSnackbarMessage.Resource(
                key = FAILED_MESSAGE_KEY,
                loadText = { BundledStrings.episode_vote_failed.read() },
                isDismissible = true,
            ),
        )
    }

    private companion object {
        const val NO_VOTE = "none"
        const val FAILED_MESSAGE_KEY = "episode_vote_failed"
    }
}
