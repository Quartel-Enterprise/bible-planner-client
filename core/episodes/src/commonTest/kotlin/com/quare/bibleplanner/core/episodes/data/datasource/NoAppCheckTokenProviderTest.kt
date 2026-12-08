package com.quare.bibleplanner.core.episodes.data.datasource

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNull

internal class NoAppCheckTokenProviderTest {
    @Test
    fun `GIVEN no App Check on the platform WHEN asking for a token THEN has none`() = runTest {
        // Given
        val provider = NoAppCheckTokenProvider()

        // When
        val token = provider.getToken()

        // Then
        assertNull(token)
    }
}
