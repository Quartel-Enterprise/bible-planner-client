package com.quare.bibleplanner.windows.bridge.appcheck

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class DebugAppCheckTokenProviderTest {
    private val lifetime = 60.minutes
    private val margin = 5.minutes
    private var exchangeCount = 0
    private lateinit var provider: DebugAppCheckTokenProvider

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

    private fun TestScope.prepareScenario(
        failingExchanges: Set<Int> = emptySet(),
        exchangeTime: Duration = Duration.ZERO,
    ) {
        provider = DebugAppCheckTokenProvider(
            exchangeToken = {
                exchangeCount++
                val number = exchangeCount
                delay(exchangeTime)
                check(number !in failingExchanges) { "Refused" }
                AppCheckToken(
                    token = "token-$number",
                    lifetime = lifetime,
                )
            },
            timeSource = testTimeSource,
        )
    }
}
