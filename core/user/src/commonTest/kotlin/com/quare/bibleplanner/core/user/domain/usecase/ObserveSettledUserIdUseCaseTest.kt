package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveSettledUserIdUseCaseTest {
    private val refreshFailure = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(Exception("offline")))
    private val authenticated = SessionStatus.Authenticated(
        session = UserSession(
            accessToken = "",
            refreshToken = "",
            expiresIn = 0,
            tokenType = "",
            user = UserInfo(
                aud = "",
                id = "user-1",
            ),
        ),
    )
    private val emissions = mutableListOf<String?>()
    private lateinit var sessionStatus: MutableStateFlow<SessionStatus>

    @Test
    fun `GIVEN a saved session still loading WHEN it restores the user THEN emits only the user id`() = runTest {
        // Given
        prepareScenario(initialStatus = SessionStatus.Initializing)

        // When
        changeStatusTo(authenticated)

        // Then
        assertEquals(listOf<String?>("user-1"), emissions)
    }

    @Test
    fun `GIVEN a saved session still loading WHEN it fails to refresh THEN emits nothing`() = runTest {
        // Given
        prepareScenario(initialStatus = SessionStatus.Initializing)

        // When
        changeStatusTo(refreshFailure)

        // Then
        assertEquals(emptyList(), emissions)
    }

    @Test
    fun `GIVEN a session failing to refresh WHEN it is rejected THEN emits null`() = runTest {
        // Given
        prepareScenario(initialStatus = refreshFailure)

        // When
        changeStatusTo(SessionStatus.NotAuthenticated())

        // Then
        assertEquals(listOf<String?>(null), emissions)
    }

    @Test
    fun `GIVEN a signed in user WHEN a refresh fails and then recovers THEN emits the user id only once`() = runTest {
        // Given
        prepareScenario(initialStatus = authenticated)

        // When
        changeStatusTo(refreshFailure)
        changeStatusTo(authenticated)

        // Then
        assertEquals(listOf<String?>("user-1"), emissions)
    }

    private fun TestScope.changeStatusTo(status: SessionStatus) {
        sessionStatus.value = status
        runCurrent()
    }

    private fun TestScope.prepareScenario(initialStatus: SessionStatus) {
        sessionStatus = MutableStateFlow(initialStatus)
        backgroundScope.launch { ObserveSettledUserIdUseCase(sessionStatus)().collect(emissions::add) }
        runCurrent()
    }
}
