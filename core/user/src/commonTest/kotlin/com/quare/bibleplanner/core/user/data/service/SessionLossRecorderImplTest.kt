package com.quare.bibleplanner.core.user.data.service

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class SessionLossRecorderImplTest {
    private val recorder = SessionLossRecorderImpl()

    @Test
    fun `GIVEN a lost session WHEN signing in again THEN it is no longer lost`() {
        // Given
        recorder.recordLost()
        val wasLost = recorder.isSessionLost.value

        // When
        recorder.recordSignedIn()

        // Then
        assertTrue(wasLost)
        assertFalse(recorder.isSessionLost.value)
    }
}
