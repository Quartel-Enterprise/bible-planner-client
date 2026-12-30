package com.quare.bibleplanner.core.provider.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class CachedAppCheckTokenProviderTest {
    private val lifetime = 60.minutes
    private val margin = 5.minutes
    private val retryDelay = 1.minutes
    private var exchangeCount = 0
    private lateinit var provider: CachedAppCheckTokenProvider

    @Test
    fun `GIVEN a token just exchanged WHEN asking again before its last five minutes THEN reuses it`() = runTest {
        // Given
        prepareScenario()
        provider.getToken()
        delay(lifetime - margin - 1.milliseconds)

        // When
        val token = provider.getToken()

        // Then
        assertEquals("token-1", token)
        assertEquals(1, exchangeCount)
    }

    @Test
    fun `GIVEN a token in its last five minutes WHEN asking again THEN exchanges another`() = runTest {
        // Given
        prepareScenario()
        provider.getToken()
        delay(lifetime - margin)

        // When
        val token = provider.getToken()

        // Then
        assertEquals("token-2", token)
        assertEquals(2, exchangeCount)
    }

    @Test
    fun `GIVEN an exchange that fails WHEN asking for a token THEN there is none`() = runTest {
        // Given
        prepareScenario(failingExchanges = setOf(1))

        // When
        val token = provider.getToken()

        // Then
        assertNull(token)
    }

    @Test
    fun `GIVEN an exchange that failed WHEN asking again THEN tries again`() = runTest {
        // Given
        prepareScenario(failingExchanges = setOf(1))
        provider.getToken()

        // When
        val token = provider.getToken()

        // Then
        assertEquals("token-2", token)
    }

    @Test
    fun `GIVEN a renewal that fails WHEN asking for a token THEN there is none until the next try`() = runTest {
        // Given
        prepareScenario(failingExchanges = setOf(2))
        provider.getToken()
        delay(lifetime)

        // When
        val tokens = List(2) { provider.getToken() }

        // Then
        assertEquals(listOf(null, "token-3"), tokens)
    }

    @Test
    fun `GIVEN a renewal that fails before the token ends WHEN asking for a token THEN the old one still serves`() =
        runTest {
            // Given
            prepareScenario(failingExchanges = setOf(2))
            provider.getToken()
            delay(lifetime - 1.minutes)

            // When
            val token = provider.getToken()

            // Then
            assertEquals("token-1", token)
            assertEquals(2, exchangeCount)
        }

    @Test
    fun `GIVEN an exchange that takes a while WHEN two ask at once THEN both share one`() = runTest {
        // Given
        prepareScenario(exchangeTime = 1.seconds)

        // When
        val tokens = List(2) { async { provider.getToken() } }.awaitAll()

        // Then
        assertEquals(listOf<String?>("token-1", "token-1"), tokens)
        assertEquals(1, exchangeCount)
    }

    @Test
    fun `GIVEN an exchange that failed WHEN asking again within the retry delay THEN does not try again`() = runTest {
        // Given
        prepareScenario(
            failingExchanges = setOf(1),
            retryDelay = retryDelay,
        )
        provider.getToken()
        delay(retryDelay - 1.milliseconds)

        // When
        val token = provider.getToken()

        // Then
        assertNull(token)
        assertEquals(1, exchangeCount)
    }

    @Test
    fun `GIVEN an exchange that failed WHEN asking again after the retry delay THEN tries again`() = runTest {
        // Given
        prepareScenario(
            failingExchanges = setOf(1),
            retryDelay = retryDelay,
        )
        provider.getToken()
        delay(retryDelay)

        // When
        val token = provider.getToken()

        // Then
        assertEquals("token-2", token)
    }

    @Test
    fun `GIVEN an exchange that failed slowly WHEN asking again THEN the retry delay counts from the failure`() =
        runTest {
            // Given
            prepareScenario(
                failingExchanges = setOf(1),
                exchangeTime = 20.seconds,
                retryDelay = retryDelay,
            )
            provider.getToken()
            delay(retryDelay - 1.seconds)

            // When
            val token = provider.getToken()

            // Then
            assertNull(token)
            assertEquals(1, exchangeCount)
        }

    @Test
    fun `GIVEN a renewal that failed WHEN asking within the retry delay THEN the old token serves without a try`() =
        runTest {
            // Given
            prepareScenario(
                failingExchanges = setOf(2),
                retryDelay = retryDelay,
            )
            provider.getToken()
            delay(lifetime - margin)
            provider.getToken()
            delay(retryDelay - 1.milliseconds)

            // When
            val token = provider.getToken()

            // Then
            assertEquals("token-1", token)
            assertEquals(2, exchangeCount)
        }

    @Test
    fun `GIVEN a token that ends within the retry delay WHEN asking for a token THEN there is none`() = runTest {
        // Given
        prepareScenario(
            failingExchanges = setOf(2),
            retryDelay = retryDelay,
        )
        provider.getToken()
        delay(lifetime - 1.seconds)
        provider.getToken()
        delay(1.seconds)

        // When
        val token = provider.getToken()

        // Then
        assertNull(token)
        assertEquals(2, exchangeCount)
    }

    @Test
    fun `GIVEN a success after a failure WHEN its token is due THEN renews it without a wait`() = runTest {
        // Given
        prepareScenario(
            failingExchanges = setOf(1),
            retryDelay = retryDelay,
        )
        provider.getToken()
        delay(retryDelay)
        provider.getToken()
        delay(lifetime - margin)

        // When
        val token = provider.getToken()

        // Then
        assertEquals("token-3", token)
    }

    @Test
    fun `GIVEN an exchange that fails after a while WHEN two ask at once THEN both share the failure`() = runTest {
        // Given
        prepareScenario(
            failingExchanges = setOf(1),
            exchangeTime = 1.seconds,
            retryDelay = retryDelay,
        )

        // When
        val tokens = List(2) { async { provider.getToken() } }.awaitAll()

        // Then
        assertEquals(listOf<String?>(null, null), tokens)
        assertEquals(1, exchangeCount)
    }

    @Test
    fun `GIVEN a caller that gave up on a slow exchange WHEN asking again THEN shares the one on its way`() = runTest {
        // Given
        prepareScenario(exchangeTime = 15.seconds)
        val abandoned = withTimeoutOrNull(10.seconds) { provider.getToken() }

        // When
        val token = provider.getToken()

        // Then
        assertNull(abandoned)
        assertEquals("token-1", token)
        assertEquals(1, exchangeCount)
    }

    @Test
    fun `GIVEN a token with only minutes left WHEN asking twice at once THEN waits before exchanging another`() =
        runTest {
            // Given
            prepareScenario(
                retryDelay = 1.minutes,
                tokenLifetime = 4.minutes,
            )

            // When
            val tokens = List(2) { provider.getToken() }

            // Then
            assertEquals(listOf<String?>("token-1", "token-1"), tokens)
            assertEquals(1, exchangeCount)
        }

    private fun TestScope.prepareScenario(
        failingExchanges: Set<Int> = emptySet(),
        exchangeTime: Duration = Duration.ZERO,
        retryDelay: Duration = Duration.ZERO,
        tokenLifetime: Duration = lifetime,
    ) {
        provider = CachedAppCheckTokenProvider(
            loadToken = {
                exchangeCount++
                val number = exchangeCount
                delay(exchangeTime)
                check(number !in failingExchanges) { "Refused" }
                AppCheckToken(
                    token = "token-$number",
                    lifetime = tokenLifetime,
                )
            },
            retryDelay = retryDelay,
            timeSource = testTimeSource,
            applicationScope = ApplicationScope(backgroundScope),
        )
    }
}
