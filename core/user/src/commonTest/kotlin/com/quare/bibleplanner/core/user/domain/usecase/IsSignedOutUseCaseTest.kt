package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IsSignedOutUseCaseTest {
    @Test
    fun `GIVEN no account WHEN asking THEN is signed out`() = runTest {
        // Given
        val useCase = IsSignedOutUseCase(
            sessionStatus = MutableStateFlow(SessionStatus.NotAuthenticated()),
            awaitSessionRestored = {},
        )

        // When
        val isSignedOut = useCase()

        // Then
        assertTrue(isSignedOut)
    }

    @Test
    fun `GIVEN a session whose refresh failed WHEN asking THEN is not signed out`() = runTest {
        // Given
        val useCase = IsSignedOutUseCase(
            sessionStatus = MutableStateFlow(
                SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(Exception("offline"))),
            ),
            awaitSessionRestored = {},
        )

        // When
        val isSignedOut = useCase()

        // Then
        assertFalse(isSignedOut)
    }
}
