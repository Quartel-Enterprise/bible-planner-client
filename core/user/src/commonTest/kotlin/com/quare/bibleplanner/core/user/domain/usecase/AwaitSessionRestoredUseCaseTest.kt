package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AwaitSessionRestoredUseCaseTest {
    @Test
    fun `GIVEN the saved session still loading WHEN waiting THEN goes on only once it loads`() = runTest {
        // Given
        val sessionStatus = MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
        var isRestored = false
        backgroundScope.launch {
            AwaitSessionRestoredUseCase(sessionStatus)()
            isRestored = true
        }
        runCurrent()
        assertFalse(isRestored)

        // When
        sessionStatus.value = SessionStatus.NotAuthenticated()
        runCurrent()

        // Then
        assertTrue(isRestored)
    }
}
