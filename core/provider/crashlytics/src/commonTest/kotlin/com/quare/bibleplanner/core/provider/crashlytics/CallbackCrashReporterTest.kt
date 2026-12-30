package com.quare.bibleplanner.core.provider.crashlytics

import kotlin.test.Test
import kotlin.test.assertEquals

internal class CallbackCrashReporterTest {
    private val recorded = mutableListOf<Throwable>()
    private val reporter = CallbackCrashReporter(recorded::add)
    private val throwable = IllegalStateException("boom")

    @Test
    fun `GIVEN collection was never turned on WHEN recording an exception THEN records nothing`() {
        // Given
        val untouchedReporter = CallbackCrashReporter(recorded::add)

        // When
        untouchedReporter.recordException(throwable)

        // Then
        assertEquals(emptyList(), recorded)
    }

    @Test
    fun `GIVEN collection is on WHEN recording an exception THEN hands it to the callback`() {
        // Given
        reporter.setCollectionEnabled(enabled = true)

        // When
        reporter.recordException(throwable)

        // Then
        assertEquals(listOf<Throwable>(throwable), recorded)
    }

    @Test
    fun `GIVEN collection was turned off again WHEN recording an exception THEN records nothing`() {
        // Given
        reporter.setCollectionEnabled(enabled = true)
        reporter.setCollectionEnabled(enabled = false)

        // When
        reporter.recordException(throwable)

        // Then
        assertEquals(emptyList(), recorded)
    }
}
