package com.quare.bibleplanner.core.connection.data

import com.quare.bibleplanner.core.connection.domain.model.ConnectionIllustration
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

internal class ConnectionAnimationsTest {
    @Test
    fun `GIVEN every drawing WHEN reading it THEN has one file for each theme`() {
        ConnectionIllustration.entries.forEach { illustration ->
            // Given
            val message = "file of $illustration"

            // When
            val light = ConnectionAnimations.readJson(
                illustration = illustration,
                isDark = false,
            )
            val dark = ConnectionAnimations.readJson(
                illustration = illustration,
                isDark = true,
            )

            // Then
            assertTrue(light.startsWith("{") && dark.startsWith("{"), message)
            assertNotEquals(
                illegal = light,
                actual = dark,
                message = message,
            )
        }
    }
}
