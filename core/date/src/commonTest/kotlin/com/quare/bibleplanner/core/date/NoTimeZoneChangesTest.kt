package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class NoTimeZoneChangesTest {
    @Test
    fun `GIVEN a platform without a time zone signal WHEN observing the changes THEN reports none`() = runTest {
        // Given
        val observeTimeZoneChanges = NoTimeZoneChanges()

        // When
        val changes = observeTimeZoneChanges().toList()

        // Then
        assertEquals(emptyList(), changes)
    }
}
