package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedControlUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeVoteRequestModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration

internal class EpisodePlayerVoteActionsTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val votesByEpisode = MutableStateFlow(
        mapOf<Int, EpisodeVoteModel?>(
            1 to EpisodeVoteModel.LIKE,
            2 to EpisodeVoteModel.DISLIKE,
        ),
    )
    private lateinit var voteActions: EpisodePlayerVoteActions
    private lateinit var authenticatedUserId: MutableStateFlow<String?>
    private lateinit var savedVotes: MutableList<EpisodeVoteRequestModel>
    private lateinit var observedEpisodes: MutableList<Pair<BookId, Int>>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var messages: MutableList<AppSnackbarMessage>
    private lateinit var keptVotes: MutableList<EpisodeVoteRequestModel>
    private lateinit var isSessionRestored: MutableStateFlow<Boolean>

    @Test
    fun `GIVEN the player loading WHEN tapping a thumb THEN neither saves tracks nor navigates`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            voteActions.vote(
                scope = this,
                state = EpisodePlayerUiState.Loading(isTheaterModeEnabled = false),
                tapped = EpisodeVoteModel.LIKE,
            )

            // Then
            assertTrue(savedVotes.isEmpty())
            assertTrue(trackedEvents.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the episode stopped WHEN tapping a thumb THEN neither saves tracks nor navigates`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val stopped = EpisodePlayerUiState.Stopped(
                bookName = "Exodus",
                episodeNumber = 3,
                title = "Episode 3",
                isTheaterModeEnabled = false,
            )

            // When
            voteActions.vote(
                scope = this,
                state = stopped,
                tapped = EpisodeVoteModel.LIKE,
            )

            // Then
            assertTrue(savedVotes.isEmpty())
            assertTrue(trackedEvents.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN no vote and signed in WHEN tapping like THEN saves a like for the episode in its language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val shown = loaded(vote = null)

            // When
            voteActions.vote(
                scope = this,
                state = shown,
                tapped = EpisodeVoteModel.LIKE,
            )

            // Then
            assertEquals(
                listOf(
                    EpisodeVoteRequestModel(
                        bookId = BookId.EXO,
                        episodeNumber = 3,
                        vote = EpisodeVoteModel.LIKE,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                savedVotes,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a like WHEN tapping like again THEN clears the vote`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val shown = loaded(vote = EpisodeVoteModel.LIKE)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.LIKE,
        )

        // Then
        assertEquals(listOf(null), savedVotes.map { request -> request.vote })
    }

    @Test
    fun `GIVEN a like WHEN tapping dislike THEN switches the vote to dislike`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val shown = loaded(vote = EpisodeVoteModel.LIKE)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.DISLIKE,
        )

        // Then
        assertEquals(listOf(EpisodeVoteModel.DISLIKE), savedVotes.map { request -> request.vote })
    }

    @Test
    fun `GIVEN a dislike WHEN tapping dislike again THEN clears the vote`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val shown = loaded(vote = EpisodeVoteModel.DISLIKE)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.DISLIKE,
        )

        // Then
        assertEquals(listOf(null), savedVotes.map { request -> request.vote })
    }

    @Test
    fun `GIVEN no vote and signed in WHEN tapping like THEN tracks the like as signed in`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val shown = loaded(vote = null)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.LIKE,
        )

        // Then
        assertEquals(
            listOf(
                EPISODE_VOTED to mapOf<String, Any>(
                    "book_id" to "exo",
                    "episode_number" to 3,
                    "vote" to "like",
                    "is_logged_in" to true,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a like WHEN tapping dislike THEN tracks a dislike`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val shown = loaded(vote = EpisodeVoteModel.LIKE)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.DISLIKE,
        )

        // Then
        assertEquals(listOf<Any?>("dislike"), trackedEvents.map { (_, params) -> params["vote"] })
    }

    @Test
    fun `GIVEN a like WHEN tapping like again THEN tracks the vote as none`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val shown = loaded(vote = EpisodeVoteModel.LIKE)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.LIKE,
        )

        // Then
        assertEquals(listOf<Any?>("none"), trackedEvents.map { (_, params) -> params["vote"] })
    }

    @Test
    fun `GIVEN signed out WHEN tapping like THEN keeps the like for sign in and opens the login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)
            val shown = loaded(vote = null)

            // When
            voteActions.vote(
                scope = this,
                state = shown,
                tapped = EpisodeVoteModel.LIKE,
            )

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(LoginNavRoute(notifyResultViaSnackbar = true))),
                commands,
            )
            assertTrue(savedVotes.isEmpty())
            assertEquals(listOf(likeRequest()), keptVotes)
        }

    @Test
    fun `GIVEN signed out WHEN tapping like THEN tracks the like as signed out`() = runTest(testDispatcher) {
        // Given
        prepareScenario(userId = null)
        val shown = loaded(vote = null)

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.LIKE,
        )

        // Then
        assertEquals(
            listOf(
                EPISODE_VOTED to mapOf<String, Any>(
                    "book_id" to "exo",
                    "episode_number" to 3,
                    "vote" to "like",
                    "is_logged_in" to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the server saves the vote WHEN saving it THEN shows no snackbar`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        voteActions.vote(
            scope = this,
            state = loaded(vote = null),
            tapped = EpisodeVoteModel.LIKE,
        )

        // Then
        assertTrue(messages.isEmpty())
        assertEquals(listOf(likeRequest()), savedVotes)
        assertTrue(keptVotes.isEmpty())
    }

    @Test
    fun `GIVEN the server refuses the vote WHEN tapping a thumb THEN shows the vote failed snackbar`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isSaved = false)

            // When
            voteActions.vote(
                scope = this,
                state = loaded(vote = null),
                tapped = EpisodeVoteModel.LIKE,
            )

            // Then
            val message = assertIs<AppSnackbarMessage.Resource>(messages.single())
            assertEquals("episode_vote_failed", message.key)
        }

    @Test
    fun `GIVEN the episode on screen WHEN observing the vote THEN shows the vote of that episode`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val episodeNumbers = MutableStateFlow(1)
            val votes = mutableListOf<EpisodeVoteModel?>()

            // When
            backgroundScope.launch {
                voteActions
                    .observeVote(
                        bookId = BookId.EXO,
                        episodeNumbers = episodeNumbers,
                    ).collect { vote -> votes += vote }
            }

            // Then
            assertEquals(listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE), votes)
            assertEquals(listOf(BookId.EXO to 1), observedEpisodes)
        }

    @Test
    fun `GIVEN the vote observed WHEN another episode comes on screen THEN shows the vote of the new episode`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val episodeNumbers = MutableStateFlow(1)
            val votes = mutableListOf<EpisodeVoteModel?>()
            backgroundScope.launch {
                voteActions
                    .observeVote(
                        bookId = BookId.EXO,
                        episodeNumbers = episodeNumbers,
                    ).collect { vote -> votes += vote }
            }

            // When
            episodeNumbers.value = 2

            // Then
            assertEquals(listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE, EpisodeVoteModel.DISLIKE), votes)
            assertEquals(listOf(BookId.EXO to 1, BookId.EXO to 2), observedEpisodes)
        }

    @Test
    fun `GIVEN another episode on screen WHEN the vote of the first one changes THEN does not show it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val episodeNumbers = MutableStateFlow(1)
            val votes = mutableListOf<EpisodeVoteModel?>()
            backgroundScope.launch {
                voteActions
                    .observeVote(
                        bookId = BookId.EXO,
                        episodeNumbers = episodeNumbers,
                    ).collect { vote -> votes += vote }
            }
            episodeNumbers.value = 2

            // When
            votesByEpisode.value += 1 to null

            // Then
            assertEquals(listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE, EpisodeVoteModel.DISLIKE), votes)
        }

    private fun likeRequest(): EpisodeVoteRequestModel = EpisodeVoteRequestModel(
        bookId = BookId.EXO,
        episodeNumber = 3,
        vote = EpisodeVoteModel.LIKE,
        language = Language.PORTUGUESE_BRAZIL,
    )

    private fun loaded(vote: EpisodeVoteModel?): EpisodePlayerUiState.Loaded = EpisodePlayerUiState.Loaded(
        bookId = BookId.EXO,
        bookName = "Exodus",
        episodeNumber = 3,
        episodeCount = 10,
        finishedCount = 0,
        title = "Episode 3",
        firstChapter = 1,
        lastChapter = 4,
        status = EpisodePlayerStatus.PLAYING,
        failure = null,
        position = Duration.ZERO,
        duration = Duration.ZERO,
        isAudioOnly = false,
        isTranscriptOpen = false,
        frame = null,
        subtitle = null,
        speakerName = null,
        transcript = emptyList(),
        currentLineNumber = null,
        timelineParts = emptyList(),
        currentTimelinePartIndex = null,
        isSubtitlesEnabled = true,
        isSpeakerNameShown = false,
        isAutoPlayNextEnabled = true,
        isTheaterModeEnabled = false,
        language = Language.PORTUGUESE_BRAZIL,
        languages = listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL),
        speed = 1f,
        speedControl = EpisodeSpeedControlUiModel(
            presets = listOf(1f),
            min = 0.25f,
            max = 2f,
            step = 0.05f,
            slower = 0.95f,
            faster = 1.05f,
        ),
        sleepTimer = EpisodeSleepTimerUiModel(
            selectedOption = ListeningSleepTimerOption.OFF,
            options = ListeningSleepTimerOption.entries,
            remaining = null,
        ),
        openSheet = null,
        nextEpisode = null,
        hasPreviousEpisode = true,
        episodes = emptyList(),
        isFinished = false,
        vote = vote,
        download = EpisodeRowDownload.Hidden,
        countdownSeconds = null,
        shareLink = "https://www.bibleplanner.app/e/exo/3",
        shareLinkAtPosition = null,
        pendingCelebrationEpisodeCount = null,
    )

    @Test
    fun `GIVEN a session whose refresh failed WHEN tapping a thumb THEN says it failed without a login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                userId = null,
                isRefreshFailing = true,
            )

            // When
            voteActions.vote(
                scope = this,
                state = loaded(vote = null),
                tapped = EpisodeVoteModel.LIKE,
            )

            // Then
            assertTrue(commands.isEmpty())
            assertTrue(savedVotes.isEmpty())
            assertEquals("episode_vote_failed", assertIs<AppSnackbarMessage.Resource>(messages.single()).key)
        }

    @Test
    fun `GIVEN the saved session still loading WHEN tapping like THEN saves it once the account is restored`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                userId = null,
                isSessionRestoring = true,
            )
            voteActions.vote(
                scope = this,
                state = loaded(vote = null),
                tapped = EpisodeVoteModel.LIKE,
            )

            // When
            authenticatedUserId.value = USER_ID
            isSessionRestored.value = true

            // Then
            assertEquals(
                listOf(
                    EpisodeVoteRequestModel(
                        bookId = BookId.EXO,
                        episodeNumber = 3,
                        vote = EpisodeVoteModel.LIKE,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                savedVotes,
            )
            assertTrue(commands.isEmpty())
            assertTrue(messages.isEmpty())
        }

    @Test
    fun `GIVEN a like tap still being saved WHEN tapping like again THEN clears it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isSessionRestoring = true)
        val shown = loaded(vote = null)
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.LIKE,
        )

        // When
        voteActions.vote(
            scope = this,
            state = shown,
            tapped = EpisodeVoteModel.LIKE,
        )
        isSessionRestored.value = true

        // Then
        assertEquals(listOf(EpisodeVoteModel.LIKE, null), savedVotes.map { request -> request.vote })
    }

    private fun TestScope.prepareScenario(
        userId: String? = USER_ID,
        isSaved: Boolean = true,
        isRefreshFailing: Boolean = false,
        isSessionRestoring: Boolean = false,
    ) {
        authenticatedUserId = MutableStateFlow(userId)
        isSessionRestored = MutableStateFlow(!isSessionRestoring)
        savedVotes = mutableListOf()
        observedEpisodes = mutableListOf()
        trackedEvents = mutableListOf()
        commands = mutableListOf()
        messages = mutableListOf()
        keptVotes = mutableListOf()
        val navigator = Navigator()
        val appSnackbarController = AppSnackbarController()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        backgroundScope.launch { appSnackbarController.messages.collect { message -> messages += message } }
        voteActions = EpisodePlayerVoteActions(
            observeEpisodeVote = { bookId, episode ->
                observedEpisodes += bookId to episode
                votesByEpisode
                    .map { votes -> votes[episode] }
                    .distinctUntilChanged()
            },
            setEpisodeVote = { bookId, episode, vote, language ->
                savedVotes += EpisodeVoteRequestModel(
                    bookId = bookId,
                    episodeNumber = episode,
                    vote = vote,
                    language = language,
                )
                isSaved
            },
            keepEpisodeVoteForSignIn = { bookId, episode, vote, language ->
                keptVotes += EpisodeVoteRequestModel(
                    bookId = bookId,
                    episodeNumber = episode,
                    vote = vote,
                    language = language,
                )
            },
            getAuthenticatedUserId = { authenticatedUserId.value },
            awaitSessionRestored = { isSessionRestored.first { isRestored -> isRestored } },
            isSignedOut = { authenticatedUserId.value == null && !isRefreshFailing },
            navigator = navigator,
            appSnackbarController = appSnackbarController,
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val EPISODE_VOTED = "episode_voted"
        const val USER_ID = "user-1"
    }
}
