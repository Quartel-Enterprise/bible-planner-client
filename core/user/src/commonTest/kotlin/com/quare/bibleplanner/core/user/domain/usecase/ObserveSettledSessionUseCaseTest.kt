package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.SettledSession
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveSettledSessionUseCaseTest {
    private val refreshFailure = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(Exception("offline")))
    private val signedIn = SettledSession.SignedIn("user-1")
    private val emissions = mutableListOf<SettledSession>()
    private lateinit var sessionStatus: MutableStateFlow<SessionStatus>

    @Test
    fun `GIVEN a saved session still loading WHEN the storage has none THEN it is missing and not signed out`() =
        runTest {
            // Given
            prepareScenario(initialStatus = SessionStatus.Initializing)

            // When
            changeStatusTo(SessionStatus.NotAuthenticated(isSignOut = false))

            // Then
            assertEquals(listOf<SettledSession>(SettledSession.Missing), emissions)
        }

    @Test
    fun `GIVEN someone signed in WHEN the session is ended THEN it is signed out`() = runTest {
        // Given
        prepareScenario(initialStatus = authenticated(accessToken = "first"))

        // When
        changeStatusTo(SessionStatus.NotAuthenticated(isSignOut = true))

        // Then
        assertEquals(listOf(signedIn, SettledSession.SignedOut), emissions)
    }

    @Test
    fun `GIVEN someone signed in WHEN the session fails to refresh and then does THEN says it only once`() = runTest {
        // Given
        prepareScenario(initialStatus = authenticated(accessToken = "first"))

        // When
        changeStatusTo(refreshFailure)
        changeStatusTo(authenticated(accessToken = "second"))

        // Then
        assertEquals(listOf<SettledSession>(signedIn), emissions)
    }

    private fun authenticated(accessToken: String): SessionStatus = SessionStatus.Authenticated(
        session = UserSession(
            accessToken = accessToken,
            refreshToken = "",
            expiresIn = 0,
            tokenType = "",
            user = UserInfo(
                aud = "",
                id = "user-1",
            ),
        ),
    )

    private fun TestScope.changeStatusTo(status: SessionStatus) {
        sessionStatus.value = status
        runCurrent()
    }

    private fun TestScope.prepareScenario(initialStatus: SessionStatus) {
        sessionStatus = MutableStateFlow(initialStatus)
        backgroundScope.launch { ObserveSettledSessionUseCase(sessionStatus)().collect(emissions::add) }
        runCurrent()
    }
}
