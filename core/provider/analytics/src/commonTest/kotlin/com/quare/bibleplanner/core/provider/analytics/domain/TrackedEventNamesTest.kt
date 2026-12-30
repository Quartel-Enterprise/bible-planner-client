package com.quare.bibleplanner.core.provider.analytics.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class TrackedEventNamesTest {
    @Test
    fun `GIVEN whoever follows the names is busy WHEN many events are tracked THEN none is lost`() = runTest {
        // Given
        val trackedEventNames = TrackedEventNames()
        val followedNames = mutableListOf<String>()
        backgroundScope.launch { trackedEventNames.names.collect { followedNames += it } }
        runCurrent()
        val names = List(1_000) { "event_$it" }

        // When
        names.forEach(trackedEventNames::onEventTracked)
        runCurrent()

        // Then
        assertEquals(names, followedNames)
    }
}
