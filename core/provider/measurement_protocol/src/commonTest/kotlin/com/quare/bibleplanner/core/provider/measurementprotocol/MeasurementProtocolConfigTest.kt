package com.quare.bibleplanner.core.provider.measurementprotocol

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class MeasurementProtocolConfigTest {
    private lateinit var config: MeasurementProtocolConfig

    @Test
    fun `GIVEN both keys WHEN checking the config THEN it is complete`() {
        // Given
        prepareScenario()

        // When
        val isComplete = config.isComplete

        // Then
        assertTrue(isComplete)
    }

    @Test
    fun `GIVEN no measurement id WHEN checking the config THEN it is not complete`() {
        // Given
        prepareScenario(measurementId = "")

        // When
        val isComplete = config.isComplete

        // Then
        assertFalse(isComplete)
    }

    @Test
    fun `GIVEN a blank measurement id WHEN checking the config THEN it is not complete`() {
        // Given
        prepareScenario(measurementId = "  ")

        // When
        val isComplete = config.isComplete

        // Then
        assertFalse(isComplete)
    }

    @Test
    fun `GIVEN no API secret WHEN checking the config THEN it is not complete`() {
        // Given
        prepareScenario(apiSecret = "")

        // When
        val isComplete = config.isComplete

        // Then
        assertFalse(isComplete)
    }

    @Test
    fun `GIVEN a blank API secret WHEN checking the config THEN it is not complete`() {
        // Given
        prepareScenario(apiSecret = "  ")

        // When
        val isComplete = config.isComplete

        // Then
        assertFalse(isComplete)
    }

    @Test
    fun `GIVEN both keys and no platform WHEN checking the config THEN it is complete`() {
        // Given
        prepareScenario(platform = "")

        // When
        val isComplete = config.isComplete

        // Then
        assertTrue(isComplete)
    }

    private fun prepareScenario(
        measurementId: String = "G-TEST",
        apiSecret: String = "very-secret",
        platform: String = "watchos",
    ) {
        config = MeasurementProtocolConfig(
            measurementId = measurementId,
            apiSecret = apiSecret,
            platform = platform,
        )
    }
}
