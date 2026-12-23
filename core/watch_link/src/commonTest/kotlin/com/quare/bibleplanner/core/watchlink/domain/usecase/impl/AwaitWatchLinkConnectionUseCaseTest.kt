package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkConnectionResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPollResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkSignInResult
import com.quare.bibleplanner.core.watchlink.fake.FakeWatchLinkRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class AwaitWatchLinkConnectionUseCaseTest {
    private val linkLife = 5.minutes
    private val grace = 2.minutes
    private val pollInterval = 3.seconds
    private val link = WatchLinkModel(
        code = "K7M2QD",
        pollToken = POLL_TOKEN,
        expiresIn = linkLife,
        pollInterval = pollInterval,
    )
    private lateinit var useCase: AwaitWatchLinkConnectionUseCase
    private lateinit var repository: FakeWatchLinkRepository

    @Test
    fun `GIVEN a code approved after some polls WHEN awaiting THEN signs in with its token and connects`() = runTest {
        // Given
        prepareScenario(
            onPoll = { call ->
                if (call < 3) WatchLinkPollResult.Pending else WatchLinkPollResult.Approved(TOKEN_HASH)
            },
        )

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.CONNECTED,
            actual = result,
        )
        assertEquals(
            expected = listOf(POLL_TOKEN, POLL_TOKEN, POLL_TOKEN),
            actual = repository.polledTokens,
        )
        assertEquals(
            expected = listOf(TOKEN_HASH),
            actual = repository.signInTokens,
        )
    }

    @Test
    fun `GIVEN a pending code WHEN awaiting THEN polls at the interval the server gave`() = runTest {
        // Given
        val pollTimes = mutableListOf<Long>()
        prepareScenario(
            onPoll = { call ->
                pollTimes += currentTime
                if (call < 4) WatchLinkPollResult.Pending else WatchLinkPollResult.Approved(TOKEN_HASH)
            },
        )

        // When
        useCase(link)

        // Then
        assertEquals(
            expected = List(3) { pollInterval },
            actual = pollTimes.zipWithNext { previous, next -> (next - previous).milliseconds },
        )
    }

    @Test
    fun `GIVEN an interval of zero WHEN awaiting THEN still waits a second between polls`() = runTest {
        // Given
        val pollTimes = mutableListOf<Long>()
        prepareScenario(
            onPoll = { call ->
                pollTimes += currentTime
                if (call < 3) WatchLinkPollResult.Pending else WatchLinkPollResult.Approved(TOKEN_HASH)
            },
        )

        // When
        useCase(link.copy(pollInterval = Duration.ZERO))

        // Then
        assertEquals(
            expected = List(2) { 1.seconds },
            actual = pollTimes.zipWithNext { previous, next -> (next - previous).milliseconds },
        )
    }

    @Test
    fun `GIVEN polls that fail for a passing reason WHEN awaiting THEN keeps polling until the approval`() = runTest {
        // Given
        prepareScenario(
            onPoll = { call ->
                if (call < 3) WatchLinkPollResult.Failed else WatchLinkPollResult.Approved(TOKEN_HASH)
            },
        )

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.CONNECTED,
            actual = result,
        )
        assertEquals(
            expected = 3,
            actual = repository.polledTokens.size,
        )
    }

    @Test
    fun `GIVEN the server says the link is gone WHEN awaiting THEN expires without signing in`() = runTest {
        // Given
        prepareScenario(
            onPoll = { call -> if (call < 2) WatchLinkPollResult.Pending else WatchLinkPollResult.Expired },
        )

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.EXPIRED,
            actual = result,
        )
        assertEquals(
            expected = 2,
            actual = repository.polledTokens.size,
        )
        assertEquals(
            expected = emptyList(),
            actual = repository.signInTokens,
        )
    }

    @Test
    fun `GIVEN a code nobody approves WHEN awaiting THEN expires once its life and the grace are over`() = runTest {
        // Given
        prepareScenario(onPoll = { WatchLinkPollResult.Pending })

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.EXPIRED,
            actual = result,
        )
        assertEquals(
            expected = linkLife + grace,
            actual = currentTime.milliseconds,
        )
    }

    @Test
    fun `GIVEN a poll that never answers WHEN awaiting THEN still expires after its life and the grace`() = runTest {
        // Given
        prepareScenario(onPoll = { awaitCancellation() })

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.EXPIRED,
            actual = result,
        )
        assertEquals(
            expected = linkLife + grace,
            actual = currentTime.milliseconds,
        )
    }

    @Test
    fun `GIVEN an approval collected during the grace WHEN awaiting THEN connects`() = runTest {
        // Given
        prepareScenario(
            onPoll = {
                if (currentTime.milliseconds > linkLife + 1.minutes) {
                    WatchLinkPollResult.Approved(TOKEN_HASH)
                } else {
                    WatchLinkPollResult.Pending
                }
            },
        )

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.CONNECTED,
            actual = result,
        )
    }

    @Test
    fun `GIVEN an approval at the end of the grace WHEN the sign-in needs retries THEN they outlive the link`() =
        runTest {
            // Given
            prepareScenario(
                onPoll = {
                    if (currentTime.milliseconds > linkLife + grace - 5.seconds) {
                        WatchLinkPollResult.Approved(TOKEN_HASH)
                    } else {
                        WatchLinkPollResult.Pending
                    }
                },
                onSignIn = { call ->
                    if (call < 4) WatchLinkSignInResult.UNAVAILABLE else WatchLinkSignInResult.SIGNED_IN
                },
            )

            // When
            val result = useCase(link)

            // Then
            assertEquals(
                expected = WatchLinkConnectionResult.CONNECTED,
                actual = result,
            )
        }

    @Test
    fun `GIVEN a sign-in that works on the fifth try WHEN awaiting THEN connects with the token of one poll`() =
        runTest {
            // Given
            prepareScenario(
                onPoll = { WatchLinkPollResult.Approved(TOKEN_HASH) },
                onSignIn = { call ->
                    if (call < SIGN_IN_TRIES) WatchLinkSignInResult.UNAVAILABLE else WatchLinkSignInResult.SIGNED_IN
                },
            )

            // When
            val result = useCase(link)

            // Then
            assertEquals(
                expected = WatchLinkConnectionResult.CONNECTED,
                actual = result,
            )
            assertEquals(
                expected = List(SIGN_IN_TRIES) { TOKEN_HASH },
                actual = repository.signInTokens,
            )
            assertEquals(
                expected = 1,
                actual = repository.polledTokens.size,
            )
        }

    @Test
    fun `GIVEN a sign-in that keeps failing WHEN awaiting THEN fails after five tries`() = runTest {
        // Given
        prepareScenario(
            onPoll = { WatchLinkPollResult.Approved(TOKEN_HASH) },
            onSignIn = { WatchLinkSignInResult.UNAVAILABLE },
        )

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.FAILED,
            actual = result,
        )
        assertEquals(
            expected = SIGN_IN_TRIES,
            actual = repository.signInTokens.size,
        )
    }

    @Test
    fun `GIVEN a token the server refuses WHEN awaiting THEN fails without trying again`() = runTest {
        // Given
        prepareScenario(
            onPoll = { WatchLinkPollResult.Approved(TOKEN_HASH) },
            onSignIn = { WatchLinkSignInResult.REFUSED },
        )

        // When
        val result = useCase(link)

        // Then
        assertEquals(
            expected = WatchLinkConnectionResult.FAILED,
            actual = result,
        )
        assertEquals(
            expected = listOf(TOKEN_HASH),
            actual = repository.signInTokens,
        )
    }

    @Test
    fun `GIVEN a wait in progress WHEN it is cancelled THEN stops polling and gives no result`() = runTest {
        // Given
        prepareScenario(onPoll = { WatchLinkPollResult.Pending })
        var result: WatchLinkConnectionResult? = null
        val waiting = launch { result = useCase(link) }
        runCurrent()

        // When
        waiting.cancelAndJoin()
        advanceTimeBy(1.minutes)

        // Then
        assertNull(result)
        assertEquals(
            expected = 1,
            actual = repository.polledTokens.size,
        )
    }

    private fun prepareScenario(
        onPoll: suspend (Int) -> WatchLinkPollResult,
        onSignIn: suspend (Int) -> WatchLinkSignInResult = { WatchLinkSignInResult.SIGNED_IN },
    ) {
        repository = FakeWatchLinkRepository(
            onPoll = onPoll,
            onSignIn = onSignIn,
        )
        useCase = AwaitWatchLinkConnectionUseCase(repository)
    }

    private companion object {
        const val POLL_TOKEN = "poll-token"
        const val TOKEN_HASH = "token-hash"
        const val SIGN_IN_TRIES = 5
    }
}
