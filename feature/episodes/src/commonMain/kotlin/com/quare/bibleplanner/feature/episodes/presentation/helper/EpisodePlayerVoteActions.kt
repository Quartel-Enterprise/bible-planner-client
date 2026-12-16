package com.quare.bibleplanner.feature.episodes.presentation.helper

import bibleplanner.feature.episodes.generated.strings.BundledStrings
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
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
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeVoteRequestModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch

/*
 * Why: the thumbs under the episode's title. Tapping the chosen one clears it and the other one switches; signed out,
 * the tap opens the login and the vote is saved once an account signs in, while this screen is still there. A session
 * whose refresh failed is still the person's: no login is offered over it (it could mix two accounts' data).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlayerVoteActions(
    private val observeEpisodeVote: ObserveEpisodeVote,
    private val setEpisodeVote: SetEpisodeVote,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val awaitSessionRestored: AwaitSessionRestored,
    private val isSignedOut: IsSignedOut,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val navigator: Navigator,
    private val appSnackbarController: AppSnackbarController,
    private val trackEvent: TrackEvent,
) {
    private val waitingForSignIn = MutableStateFlow<EpisodeVoteRequestModel?>(null)

    fun observeVote(
        bookId: BookId,
        episodeNumbers: Flow<Int>,
    ): Flow<EpisodeVoteModel?> = episodeNumbers.flatMapLatest { episodeNumber ->
        observeEpisodeVote(
            bookId = bookId,
            episode = episodeNumber,
        )
    }

    /*
     * Why: the vote tapped signed out, once an account signed in; it is handed out once. The screen shown again while
     * still signed out means the login was left, so that vote is dropped rather than saved at some later sign-in.
     */
    fun observeSignedInVotes(isShown: Flow<Boolean?>): Flow<EpisodeVoteRequestModel> = merge(
        combine(
            waitingForSignIn,
            observeAuthenticatedUserId(),
        ) { request, userId -> request?.takeIf { userId != null } }
            .filterNotNull()
            .onEach { waitingForSignIn.value = null },
        isShown
            .filter { isScreenShown -> isScreenShown == true && waitingForSignIn.value != null && isSignedOut() }
            .transform<Boolean?, EpisodeVoteRequestModel> { waitingForSignIn.value = null },
    )

    // Why: the vote is for the episode on screen, in the language it plays.
    fun vote(
        scope: CoroutineScope,
        state: EpisodePlayerUiState,
        tapped: EpisodeVoteModel,
    ) {
        val shown = state as? EpisodePlayerUiState.Loaded ?: return
        scope.launch {
            vote(
                shown = shown,
                tapped = tapped,
            )
        }
    }

    private suspend fun vote(
        shown: EpisodePlayerUiState.Loaded,
        tapped: EpisodeVoteModel,
    ) {
        val voteRequest = EpisodeVoteRequestModel(
            bookId = shown.bookId,
            episodeNumber = shown.episodeNumber,
            vote = if (tapped == shown.vote) null else tapped,
            language = shown.language,
        )
        // Why: at launch the saved session loads after the page; a signed-in tap then isn't taken for a signed-out one.
        awaitSessionRestored()
        val isLoggedIn = getAuthenticatedUserId() != null
        trackEvent(
            name = AnalyticsEventNames.EPISODE_VOTED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to voteRequest.bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to voteRequest.episodeNumber,
                AnalyticsParams.VOTE to (voteRequest.vote?.name?.lowercase() ?: NO_VOTE),
                AnalyticsParams.IS_LOGGED_IN to isLoggedIn,
            ),
        )
        when {
            isLoggedIn -> save(voteRequest)

            isSignedOut() -> {
                waitingForSignIn.value = voteRequest
                navigator.navigate(LoginNavRoute(notifyResultViaSnackbar = true))
            }

            else -> showFailure()
        }
    }

    // Why: the vote shows at once and goes back if the server refuses it, which the message then explains.
    suspend fun save(request: EpisodeVoteRequestModel) {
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
