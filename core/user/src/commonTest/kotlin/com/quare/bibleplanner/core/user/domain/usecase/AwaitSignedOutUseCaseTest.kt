package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AwaitSignedOutUseCaseTest {
    private val refreshFailure = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(Exception("offline")))
    private lateinit var sessionStatus: MutableStateFlow<SessionStatus>
    private var isSignedOut = false

    @Test
    fun `GIVEN a session still loading WHEN it fails to refresh THEN keeps waiting`() = runTest {
        // Given
        prepareScenario(initialStatus = SessionStatus.Initializing)

        // When
        sessionStatus.value = refreshFailure
        runCurrent()

        // Then
        assertFalse(isSignedOut)
    }

    @Test
    fun `GIVEN a session failing to refresh WHEN it signs out THEN goes on`() = runTest {
        // Given
        prepareScenario(initialStatus = refreshFailure)

        // When
        sessionStatus.value = SessionStatus.NotAuthenticated()
        runCurrent()

        // Then
        assertTrue(isSignedOut)
    }

    private fun TestScope.prepareScenario(initialStatus: SessionStatus) {
        sessionStatus = MutableStateFlow(initialStatus)
        backgroundScope.launch {
            AwaitSignedOutUseCase(sessionStatus)()
            isSignedOut = true
        }
        runCurrent()
    }
}
