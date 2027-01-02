package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MapConnectionCauseTest {
    @Test
    fun `GIVEN every shared cause WHEN going to the app and back THEN gets the same cause`() {
        // Given
        val causes = ConnectionFailureCause.entries

        // When
        val returned = causes.map { cause -> cause.toState().toShared() }

        // Then
        assertEquals<List<ConnectionFailureCause>>(causes, returned)
    }
}
