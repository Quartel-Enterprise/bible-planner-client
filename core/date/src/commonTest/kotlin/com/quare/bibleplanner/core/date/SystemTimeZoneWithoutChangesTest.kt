package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SystemTimeZoneWithoutChangesTest {
    @Test
    fun `GIVEN a platform without a time zone signal WHEN observing the zone THEN reports only the current one`() =
        runTest {
            // Given
            val observeSystemTimeZone = SystemTimeZoneWithoutChanges()

            // When
            val timeZones = observeSystemTimeZone().toList()

            // Then
            assertEquals(listOf(systemTimeZone), timeZones)
        }
}
