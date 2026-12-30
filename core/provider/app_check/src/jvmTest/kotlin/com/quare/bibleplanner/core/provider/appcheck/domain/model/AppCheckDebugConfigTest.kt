package com.quare.bibleplanner.core.provider.appcheck.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

internal class AppCheckDebugConfigTest {
    private val values = mapOf(
        "appId" to "1:123:web:abc",
        "apiKey" to "fake-key",
        "debugToken" to "fake-debug-token",
    )

    @Test
    fun `GIVEN every value with spaces around WHEN making the config THEN has them trimmed`() {
        // Given
        val spaced = values.mapValues { (_, value) -> " $value " }

        // When
        val config = makeOrNull(spaced)

        // Then
        assertEquals(
            AppCheckDebugConfig(
                appId = "1:123:web:abc",
                apiKey = "fake-key",
                debugToken = "fake-debug-token",
            ),
            config,
        )
    }

    @Test
    fun `GIVEN one of the values missing WHEN making the config THEN there is none`() {
        // Given
        val incomplete = values.keys.map { key -> values - key }

        // When
        val configs = incomplete.mapNotNull(::makeOrNull)

        // Then
        assertEquals(emptyList(), configs)
    }

    @Test
    fun `GIVEN one of the values blank WHEN making the config THEN there is none`() {
        // Given
        val blank = values.keys.map { key -> values + (key to "  ") }

        // When
        val configs = blank.mapNotNull(::makeOrNull)

        // Then
        assertEquals(emptyList(), configs)
    }

    @Test
    fun `GIVEN no value WHEN making the config THEN there is none`() {
        // Given
        val none = emptyMap<String, String>()

        // When
        val config = makeOrNull(none)

        // Then
        assertNull(config)
    }

    @Test
    fun `GIVEN a config WHEN turning it into text THEN neither the API key nor the debug token shows`() {
        // Given
        val config = checkNotNull(makeOrNull(values))

        // When
        val text = config.toString()

        // Then
        assertFalse("fake-key" in text || "fake-debug-token" in text)
    }

    private fun makeOrNull(values: Map<String, String>): AppCheckDebugConfig? = AppCheckDebugConfig.ofOrNull(
        appId = values["appId"],
        apiKey = values["apiKey"],
        debugToken = values["debugToken"],
    )
}
