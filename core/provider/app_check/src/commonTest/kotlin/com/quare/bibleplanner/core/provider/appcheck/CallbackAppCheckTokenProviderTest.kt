package com.quare.bibleplanner.core.provider.appcheck

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class CallbackAppCheckTokenProviderTest {
    @Test
    fun `GIVEN the callback gives a token WHEN asking for a token THEN has it`() = runTest {
        // Given
        val provider = CallbackAppCheckTokenProvider { TOKEN }

        // When
        val token = provider.getToken()

        // Then
        assertEquals(
            expected = TOKEN,
            actual = token,
        )
    }

    @Test
    fun `GIVEN the callback has no token WHEN asking for a token THEN has none`() = runTest {
        // Given
        val provider = CallbackAppCheckTokenProvider { null }

        // When
        val token = provider.getToken()

        // Then
        assertNull(token)
    }

    @Test
    fun `GIVEN the callback fails WHEN asking for a token THEN has none`() = runTest {
        // Given
        val provider = CallbackAppCheckTokenProvider { throw IllegalStateException("reCAPTCHA failed") }

        // When
        val token = provider.getToken()

        // Then
        assertNull(token)
    }

    private companion object {
        const val TOKEN = "app-check-token"
    }
}
