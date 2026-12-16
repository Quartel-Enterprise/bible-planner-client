package com.quare.bibleplanner.core.episodes.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeVoteRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.datasource.KeptEpisodeVoteStore
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeVoteDto
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeVoteMapper
import com.quare.bibleplanner.core.episodes.data.model.EpisodeVoteKeyModel
import com.quare.bibleplanner.core.episodes.data.model.KeptEpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

internal class EpisodeVoteRepositoryImplTest {
    private val userOneKey = EpisodeVoteKeyModel(
        userId = USER_ONE,
        book = "1-samuel",
        episode = 3,
    )
    private val userTwoKey = userOneKey.copy(userId = USER_TWO)
    private lateinit var repository: EpisodeVoteRepositoryImpl
    private lateinit var remote: FakeEpisodeVoteRemoteDataSource
    private lateinit var userId: MutableStateFlow<String?>
    private lateinit var keptVoteStore: KeptEpisodeVoteStore
    private val signInWindow: Duration = 10.minutes
    private val tappedAtMillis = 1_000_000L
    private var nowMillis = 0L
    private var hasRefreshFailed = false

    @Test
    fun `GIVEN no account WHEN observing the vote THEN emits null without asking the server`() = runTest {
        // Given
        prepareScenario(signedInUserId = null)

        // When
        val emitted = observe()

        // Then
        assertEquals(listOf<EpisodeVoteModel?>(null), emitted)
        assertTrue(remote.fetchedKeys.isEmpty())
    }

    @Test
    fun `GIVEN a like on the server WHEN observing THEN asks for that user book and episode and emits like`() =
        runTest {
            // Given
            prepareScenario(
                serverRows = listOf(
                    dto(
                        key = userOneKey,
                        vote = "like",
                    ),
                ),
            )

            // When
            val emitted = observe()

            // Then
            assertEquals(listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE), emitted)
            assertEquals(listOf(userOneKey), remote.fetchedKeys)
        }

    @Test
    fun `GIVEN no row on the server WHEN observing the vote THEN emits null`() = runTest {
        // Given
        prepareScenario(serverRows = emptyList())

        // When
        val emitted = observe()

        // Then
        assertEquals(listOf<EpisodeVoteModel?>(null), emitted)
    }

    @Test
    fun `GIVEN a value the app does not know on the server WHEN observing the vote THEN emits null`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "love",
                ),
            ),
        )

        // When
        val emitted = observe()

        // Then
        assertEquals(listOf<EpisodeVoteModel?>(null), emitted)
    }

    @Test
    fun `GIVEN a vote changed on another device WHEN observing it again THEN the server is asked again`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        observe()
        remote.replaceRow(
            dto(
                key = userOneKey,
                vote = "dislike",
            ),
        )

        // When
        val emitted = observe()

        // Then
        assertEquals(EpisodeVoteModel.DISLIKE, emitted.last())
        assertEquals(listOf(userOneKey, userOneKey), remote.fetchedKeys)
    }

    @Test
    fun `GIVEN the first fetch still running WHEN observing it again THEN the server is asked once`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        remote.fetchGate = CompletableDeferred()
        val first = observe()

        // When
        val second = observe()
        remote.fetchGate?.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf(null, EpisodeVoteModel.LIKE), first)
        assertEquals(listOf(null, EpisodeVoteModel.LIKE), second)
        assertEquals(listOf(userOneKey), remote.fetchedKeys)
    }

    @Test
    fun `GIVEN the fetch fails WHEN observing the vote THEN emits null`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        remote.fetchError = IllegalStateException("offline")

        // When
        val emitted = observe()

        // Then
        assertEquals(listOf<EpisodeVoteModel?>(null), emitted)
    }

    @Test
    fun `GIVEN a fetch that failed WHEN observing the vote again THEN asks the server again and emits its vote`() =
        runTest {
            // Given
            prepareScenario(
                serverRows = listOf(
                    dto(
                        key = userOneKey,
                        vote = "like",
                    ),
                ),
            )
            remote.fetchError = IllegalStateException("offline")
            observeFirst()
            remote.fetchError = null

            // When
            val vote = observeFirst()

            // Then
            assertEquals(EpisodeVoteModel.LIKE, vote)
            assertEquals(listOf(userOneKey, userOneKey), remote.fetchedKeys)
        }

    @Test
    fun `GIVEN the server has not answered the vote yet WHEN voting THEN observers see the new vote at once`() =
        runTest {
            // Given
            prepareScenario(serverRows = emptyList())
            val emitted = observe()
            remote.writeGate = CompletableDeferred()

            // When
            backgroundScope.launch { vote(EpisodeVoteModel.LIKE) }
            runCurrent()

            // Then
            assertEquals(EpisodeVoteModel.LIKE, emitted.last())
            assertTrue(remote.upserts.isEmpty())
        }

    @Test
    fun `GIVEN an account WHEN liking THEN upserts the book slug episode like and the language tag`() = runTest {
        // Given
        prepareScenario(serverRows = emptyList())

        // When
        vote(
            vote = EpisodeVoteModel.LIKE,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeVoteDto(
                    userId = USER_ONE,
                    book = "1-samuel",
                    episode = 3,
                    vote = "like",
                    language = "pt-BR",
                ),
            ),
            remote.upserts,
        )
    }

    @Test
    fun `GIVEN an account WHEN disliking THEN upserts dislike with the language tag`() = runTest {
        // Given
        prepareScenario(serverRows = emptyList())

        // When
        vote(
            vote = EpisodeVoteModel.DISLIKE,
            language = Language.SPANISH,
        )

        // Then
        val upserted = remote.upserts.single()
        assertEquals("dislike", upserted.vote)
        assertEquals("es", upserted.language)
    }

    @Test
    fun `GIVEN a like on the server WHEN clearing the vote THEN deletes the row and observers see no vote`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        val emitted = observe()

        // When
        vote(vote = null)
        runCurrent()

        // Then
        assertEquals(listOf(userOneKey), remote.deletedKeys)
        assertTrue(remote.upserts.isEmpty())
        assertNull(emitted.last())
    }

    @Test
    fun `GIVEN a like WHEN the server refuses a dislike THEN throws and the vote goes back to like`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        val emitted = observe()
        remote.refusedVotes += "dislike"

        // When
        val result = runCatching { vote(EpisodeVoteModel.DISLIKE) }
        runCurrent()

        // Then
        val error = result.exceptionOrNull()
        assertIs<IllegalStateException>(error)
        assertEquals("refused", error.message)
        assertEquals(EpisodeVoteModel.LIKE, emitted.last())
    }

    @Test
    fun `GIVEN a like WHEN the server refuses clearing it THEN throws and the vote goes back to like`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        val emitted = observe()
        remote.refusesDeletes = true

        // When
        val result = runCatching { vote(vote = null) }
        runCurrent()

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals(EpisodeVoteModel.LIKE, emitted.last())
    }

    @Test
    fun `GIVEN a later tap showing its vote WHEN the earlier tap is refused THEN the later vote stays`() = runTest {
        // Given
        prepareScenario(serverRows = emptyList())
        observe()
        remote.writeGate = CompletableDeferred()
        remote.refusedVotes += "like"
        val results = mutableListOf<Result<Unit>>()
        launch { results += runCatching { vote(EpisodeVoteModel.LIKE) } }
        runCurrent()
        launch { results += runCatching { vote(EpisodeVoteModel.DISLIKE) } }
        runCurrent()

        // When
        remote.writeGate?.complete(Unit)
        advanceUntilIdle()

        // Then
        assertEquals(EpisodeVoteModel.DISLIKE, observeFirst())
        assertEquals(listOf(false, true), results.map { result -> result.isSuccess })
    }

    @Test
    fun `GIVEN no vote on the server WHEN the server refuses two quick taps THEN no vote is shown`() = runTest {
        // Given
        prepareScenario(serverRows = emptyList())
        observe()
        remote.writeGate = CompletableDeferred()
        remote.refusedVotes += listOf("like", "dislike")
        launch { runCatching { vote(EpisodeVoteModel.LIKE) } }
        runCurrent()
        launch { runCatching { vote(EpisodeVoteModel.DISLIKE) } }
        runCurrent()

        // When
        remote.writeGate?.complete(Unit)
        advanceUntilIdle()

        // Then
        assertNull(observeFirst())
    }

    @Test
    fun `GIVEN no account WHEN voting THEN throws and neither writes nor shows the vote`() = runTest {
        // Given
        prepareScenario(signedInUserId = null)
        val emitted = observe()

        // When
        val result = runCatching { vote(EpisodeVoteModel.LIKE) }
        runCurrent()

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
        assertTrue(remote.upserts.isEmpty())
        assertTrue(remote.deletedKeys.isEmpty())
        assertEquals(listOf<EpisodeVoteModel?>(null), emitted)
    }

    @Test
    fun `GIVEN the first fetch still running WHEN voting THEN the older fetch answer does not replace it`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        remote.fetchGate = CompletableDeferred()
        val emitted = observe()
        vote(EpisodeVoteModel.DISLIKE)

        // When
        remote.fetchGate?.complete(Unit)
        runCurrent()

        // Then
        assertEquals(EpisodeVoteModel.DISLIKE, emitted.last())
        assertTrue(EpisodeVoteModel.LIKE !in emitted)
    }

    @Test
    fun `GIVEN the first fetch still running WHEN a vote is refused THEN the server vote shows once fetched`() =
        runTest {
            // Given
            prepareScenario(
                serverRows = listOf(
                    dto(
                        key = userOneKey,
                        vote = "like",
                    ),
                ),
            )
            remote.fetchGate = CompletableDeferred()
            remote.refusedVotes += "dislike"
            val emitted = observe()
            runCatching { vote(EpisodeVoteModel.DISLIKE) }

            // When
            remote.fetchGate?.complete(Unit)
            runCurrent()

            // Then
            assertEquals(EpisodeVoteModel.LIKE, emitted.last())
        }

    @Test
    fun `GIVEN a like under one account WHEN switching to another account THEN shows the vote of the other account`() =
        runTest {
            // Given
            prepareScenario(
                serverRows = listOf(
                    dto(
                        key = userOneKey,
                        vote = "like",
                    ),
                    dto(
                        key = userTwoKey,
                        vote = "dislike",
                    ),
                ),
            )
            val emitted = observe()

            // When
            userId.value = USER_TWO
            runCurrent()

            // Then
            assertEquals(
                listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE, EpisodeVoteModel.DISLIKE),
                emitted,
            )
            assertEquals(listOf(userOneKey, userTwoKey), remote.fetchedKeys)
        }

    @Test
    fun `GIVEN a vote set under one account WHEN switching to an account with no vote THEN shows no vote`() = runTest {
        // Given
        prepareScenario(serverRows = emptyList())
        val emitted = observe()
        vote(EpisodeVoteModel.LIKE)
        runCurrent()

        // When
        userId.value = USER_TWO
        runCurrent()

        // Then
        assertNull(emitted.last())
    }

    @Test
    fun `GIVEN a write still running WHEN tapping again THEN the writes reach the server one by one in tap order`() =
        runTest {
            // Given
            prepareScenario(serverRows = emptyList())
            remote.writeGate = CompletableDeferred()
            launch { vote(EpisodeVoteModel.LIKE) }
            runCurrent()
            launch { vote(EpisodeVoteModel.DISLIKE) }
            runCurrent()
            val startedBeforeTheFirstAnswered = remote.startedWrites.toList()

            // When
            remote.writeGate?.complete(Unit)
            advanceUntilIdle()
            // Why: the saves run on the application scope, which advanceUntilIdle leaves alone once the taps wait.
            runCurrent()

            // Then
            assertEquals(listOf<String?>("like"), startedBeforeTheFirstAnswered)
            assertEquals(listOf("like", "dislike"), remote.upserts.map { upserted -> upserted.vote })
        }

    @Test
    fun `GIVEN a fetch whose screen closed WHEN the server answers THEN another screen shows the vote`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        remote.fetchGate = CompletableDeferred()
        val closedScreen = launch { observeFirst() }
        runCurrent()
        val otherScreen = observe()
        closedScreen.cancel()
        runCurrent()

        // When
        remote.fetchGate?.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf(userOneKey), remote.fetchedKeys)
        assertEquals(EpisodeVoteModel.LIKE, otherScreen.last())
    }

    @Test
    fun `GIVEN a save whose screen closed WHEN the server answers THEN the vote is saved and settles`() = runTest {
        // Given
        prepareScenario()
        remote.writeGate = CompletableDeferred()
        val closedScreen = launch { vote(EpisodeVoteModel.LIKE) }
        runCurrent()

        // When
        closedScreen.cancel()
        remote.writeGate?.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf("like"), remote.upserts.map { upserted -> upserted.vote })
        assertEquals(EpisodeVoteModel.LIKE, observeFirst())
    }

    @Test
    fun `GIVEN a vote of user one shown WHEN the session refresh fails THEN the vote stays without a new fetch`() =
        runTest {
            // Given
            prepareScenario(
                serverRows = listOf(
                    dto(
                        key = userOneKey,
                        vote = "like",
                    ),
                ),
            )
            val emitted = observe()
            hasRefreshFailed = true

            // When
            userId.value = null
            runCurrent()

            // Then
            assertEquals(listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE), emitted)
            assertEquals(listOf(userOneKey), remote.fetchedKeys)
        }

    @Test
    fun `GIVEN a vote of user one shown WHEN signing out THEN emits null`() = runTest {
        // Given
        prepareScenario(
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )
        val emitted = observe()

        // When
        userId.value = null
        runCurrent()

        // Then
        assertEquals(listOf(EpisodeVoteModel.LIKE, null), emitted)
    }

    @Test
    fun `GIVEN a cold start whose session refresh failed WHEN observing the vote THEN emits null without a fetch`() =
        runTest {
            // Given
            prepareScenario(
                serverRows = listOf(
                    dto(
                        key = userOneKey,
                        vote = "like",
                    ),
                ),
                signedInUserId = null,
                hasRefreshFailed = true,
            )

            // When
            val emitted = observe()

            // Then
            assertEquals(listOf<EpisodeVoteModel?>(null), emitted)
            assertTrue(remote.fetchedKeys.isEmpty())
        }

    @Test
    fun `GIVEN no account WHEN keeping a like for sign in THEN keeps the slug episode like language and tap time`() =
        runTest {
            // Given
            prepareScenario(signedInUserId = null)
            nowMillis = tappedAtMillis

            // When
            keepForSignIn(
                vote = EpisodeVoteModel.LIKE,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // Then
            assertEquals(
                KeptEpisodeVoteModel(
                    book = "1-samuel",
                    episode = 3,
                    vote = "like",
                    languageTag = "pt-BR",
                    tappedAtMillis = tappedAtMillis,
                ),
                keptVoteStore.takeOrNull(),
            )
            assertTrue(remote.upserts.isEmpty())
        }

    @Test
    fun `GIVEN a like kept 9 minutes ago WHEN applying it after a sign in THEN upserts it and shows it`() = runTest {
        // Given
        prepareSignInAfterKeeping(
            vote = EpisodeVoteModel.LIKE,
            elapsed = 9.minutes,
        )

        // When
        repository.applyVoteKeptForSignIn()

        // Then
        assertEquals(
            listOf(
                EpisodeVoteDto(
                    userId = USER_ONE,
                    book = "1-samuel",
                    episode = 3,
                    vote = "like",
                    language = "es",
                ),
            ),
            remote.upserts,
        )
        assertEquals(EpisodeVoteModel.LIKE, observeFirst())
    }

    @Test
    fun `GIVEN a like kept exactly 10 minutes ago WHEN applying it after a sign in THEN upserts it`() = runTest {
        // Given
        prepareSignInAfterKeeping(
            vote = EpisodeVoteModel.LIKE,
            elapsed = signInWindow,
        )

        // When
        repository.applyVoteKeptForSignIn()

        // Then
        assertEquals(listOf("like"), remote.upserts.map { upserted -> upserted.vote })
    }

    @Test
    fun `GIVEN a like kept over 10 minutes ago WHEN applying it after a sign in THEN saves nothing and drops it`() =
        runTest {
            // Given
            prepareSignInAfterKeeping(
                vote = EpisodeVoteModel.LIKE,
                elapsed = signInWindow + 1.milliseconds,
            )

            // When
            repository.applyVoteKeptForSignIn()

            // Then
            assertTrue(remote.upserts.isEmpty())
            assertTrue(remote.deletedKeys.isEmpty())
            assertNull(keptVoteStore.takeOrNull())
        }

    @Test
    fun `GIVEN a cleared vote kept WHEN applying it after a sign in THEN deletes the vote of that account`() = runTest {
        // Given
        prepareSignInAfterKeeping(
            vote = null,
            elapsed = 1.minutes,
            serverRows = listOf(
                dto(
                    key = userOneKey,
                    vote = "like",
                ),
            ),
        )

        // When
        repository.applyVoteKeptForSignIn()

        // Then
        assertEquals(listOf(userOneKey), remote.deletedKeys)
        assertTrue(remote.upserts.isEmpty())
        assertNull(observeFirst())
    }

    @Test
    fun `GIVEN nothing kept WHEN applying the kept vote THEN writes nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.applyVoteKeptForSignIn()

        // Then
        assertTrue(remote.upserts.isEmpty())
        assertTrue(remote.deletedKeys.isEmpty())
    }

    @Test
    fun `GIVEN a kept like already applied WHEN applying the kept vote again THEN writes it once`() = runTest {
        // Given
        prepareSignInAfterKeeping(
            vote = EpisodeVoteModel.LIKE,
            elapsed = 1.minutes,
        )
        repository.applyVoteKeptForSignIn()

        // When
        repository.applyVoteKeptForSignIn()

        // Then
        assertEquals(1, remote.upserts.size)
        assertTrue(remote.deletedKeys.isEmpty())
    }

    @Test
    fun `GIVEN a like then a dislike kept WHEN applying the kept vote after a sign in THEN upserts only the dislike`() =
        runTest {
            // Given
            prepareSignInAfterKeeping(
                vote = EpisodeVoteModel.LIKE,
                elapsed = 1.minutes,
            )
            keepForSignIn(vote = EpisodeVoteModel.DISLIKE)

            // When
            repository.applyVoteKeptForSignIn()

            // Then
            assertEquals(listOf("dislike"), remote.upserts.map { upserted -> upserted.vote })
        }

    private suspend fun TestScope.prepareSignInAfterKeeping(
        vote: EpisodeVoteModel?,
        elapsed: Duration,
        serverRows: List<EpisodeVoteDto> = emptyList(),
    ) {
        prepareScenario(
            serverRows = serverRows,
            signedInUserId = null,
        )
        nowMillis = tappedAtMillis
        keepForSignIn(
            vote = vote,
            language = Language.SPANISH,
        )
        userId.value = USER_ONE
        nowMillis = tappedAtMillis + elapsed.inWholeMilliseconds
    }

    private suspend fun keepForSignIn(
        vote: EpisodeVoteModel?,
        language: Language = Language.SPANISH,
    ) {
        repository.keepVoteForSignIn(
            bookId = BookId.FIRST_SA,
            episode = 3,
            vote = vote,
            language = language,
        )
    }

    private fun TestScope.observe(): List<EpisodeVoteModel?> {
        val emitted = mutableListOf<EpisodeVoteModel?>()
        backgroundScope.launch {
            repository
                .observeVote(
                    bookId = BookId.FIRST_SA,
                    episode = 3,
                ).collect { vote -> emitted += vote }
        }
        runCurrent()
        return emitted
    }

    private suspend fun observeFirst(): EpisodeVoteModel? = repository
        .observeVote(
            bookId = BookId.FIRST_SA,
            episode = 3,
        ).first()

    private suspend fun vote(
        vote: EpisodeVoteModel?,
        language: Language = Language.ENGLISH,
    ) {
        repository.setVote(
            bookId = BookId.FIRST_SA,
            episode = 3,
            vote = vote,
            language = language,
        )
    }

    private fun dto(
        key: EpisodeVoteKeyModel,
        vote: String,
    ): EpisodeVoteDto = EpisodeVoteDto(
        userId = key.userId,
        book = key.book,
        episode = key.episode,
        vote = vote,
        language = "en",
    )

    private fun TestScope.prepareScenario(
        serverRows: List<EpisodeVoteDto> = emptyList(),
        signedInUserId: String? = USER_ONE,
        hasRefreshFailed: Boolean = false,
    ) {
        userId = MutableStateFlow(signedInUserId)
        val currentUserId = userId
        this@EpisodeVoteRepositoryImplTest.hasRefreshFailed = hasRefreshFailed
        nowMillis = 0L
        remote = FakeEpisodeVoteRemoteDataSource(serverRows)
        keptVoteStore = KeptEpisodeVoteStore(FakePreferencesDataStore(emptyPreferences()))
        repository = EpisodeVoteRepositoryImpl(
            remoteDataSource = remote,
            observeAuthenticatedUserId = { currentUserId },
            getAuthenticatedUserId = { currentUserId.value },
            bookSlugMapper = BookSlugMapper(),
            languageMapper = EpisodeLanguageMapper(),
            voteMapper = EpisodeVoteMapper(),
            applicationScope = ApplicationScope(backgroundScope),
            isSignedOut = { currentUserId.value == null && !this@EpisodeVoteRepositoryImplTest.hasRefreshFailed },
            keptVoteStore = keptVoteStore,
            currentTimestampProvider = { nowMillis },
        )
    }

    private companion object {
        const val USER_ONE = "user-1"
        const val USER_TWO = "user-2"
    }
}

private class FakeEpisodeVoteRemoteDataSource(
    serverRows: List<EpisodeVoteDto>,
) : EpisodeVoteRemoteDataSource {
    private val rows = serverRows
        .associateBy { row ->
            EpisodeVoteKeyModel(
                userId = row.userId,
                book = row.book,
                episode = row.episode,
            )
        }.toMutableMap()
    val fetchedKeys = mutableListOf<EpisodeVoteKeyModel>()
    val upserts = mutableListOf<EpisodeVoteDto>()
    val deletedKeys = mutableListOf<EpisodeVoteKeyModel>()
    val startedWrites = mutableListOf<String?>()
    val refusedVotes = mutableSetOf<String>()
    var refusesDeletes = false
    var fetchError: Throwable? = null
    var fetchGate: CompletableDeferred<Unit>? = null
    var writeGate: CompletableDeferred<Unit>? = null

    fun replaceRow(dto: EpisodeVoteDto) {
        rows[
            EpisodeVoteKeyModel(
                userId = dto.userId,
                book = dto.book,
                episode = dto.episode,
            ),
        ] = dto
    }

    override suspend fun fetchVoteOrNull(key: EpisodeVoteKeyModel): EpisodeVoteDto? {
        fetchedKeys += key
        fetchGate?.await()
        fetchError?.let { throw it }
        return rows[key]
    }

    override suspend fun upsert(dto: EpisodeVoteDto) {
        startedWrites += dto.vote
        writeGate?.await()
        if (dto.vote in refusedVotes) throw IllegalStateException("refused")
        upserts += dto
        rows[
            EpisodeVoteKeyModel(
                userId = dto.userId,
                book = dto.book,
                episode = dto.episode,
            ),
        ] = dto
    }

    override suspend fun delete(key: EpisodeVoteKeyModel) {
        startedWrites += null
        writeGate?.await()
        if (refusesDeletes) throw IllegalStateException("refused")
        deletedKeys += key
        rows.remove(key)
    }
}
