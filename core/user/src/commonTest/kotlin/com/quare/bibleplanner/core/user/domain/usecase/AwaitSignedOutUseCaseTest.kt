package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AwaitSignedOutUseCaseTest {
    @Test
    fun `GIVEN a session loading and then failing to refresh WHEN waiting THEN goes on only once signed out`() =
        runTest {
            // Given
            val sessionStatus = MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
            var isSignedOut = false
            backgroundScope.launch {
                AwaitSignedOutUseCase(sessionStatus)()
                isSignedOut = true
            }
            runCurrent()
            assertFalse(isSignedOut)
            sessionStatus.value = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(Exception("offline")))
            runCurrent()
            assertFalse(isSignedOut)

            // When
            sessionStatus.value = SessionStatus.NotAuthenticated()
            runCurrent()

            // Then
            assertTrue(isSignedOut)
        }
}
