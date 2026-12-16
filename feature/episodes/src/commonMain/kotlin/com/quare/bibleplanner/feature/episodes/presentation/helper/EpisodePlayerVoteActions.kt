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
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeVoteRequestModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/*
 * Why: the thumbs under the episode's title. Tapping the chosen one clears it and the other one switches; signed out,
 * the tap opens the login and the vote is saved once an account signs in, while this screen is still there.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlayerVoteActions(
    private val observeEpisodeVote: ObserveEpisodeVote,
    private val setEpisodeVote: SetEpisodeVote,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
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

    // Why: the vote tapped signed out, once an account signed in; it is handed out once.
    fun observeSignedInVotes(): Flow<EpisodeVoteRequestModel> = combine(
        waitingForSignIn,
        observeAuthenticatedUserId(),
    ) { request, userId -> request?.takeIf { userId != null } }
        .filterNotNull()
        .onEach { waitingForSignIn.value = null }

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
        if (isLoggedIn) {
            save(voteRequest)
        } else {
            waitingForSignIn.value = voteRequest
            navigator.navigate(LoginNavRoute(notifyResultViaSnackbar = true))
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
        if (isSaved) return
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
