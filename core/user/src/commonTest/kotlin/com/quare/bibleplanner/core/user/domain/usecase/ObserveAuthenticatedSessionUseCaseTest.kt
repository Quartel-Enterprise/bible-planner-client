package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.AuthenticatedSession
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionSource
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
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ObserveAuthenticatedSessionUseCaseTest {
    private lateinit var sessionStatus: MutableStateFlow<SessionStatus>
    private lateinit var emissions: List<AuthenticatedSession?>
    private val createdAt: Instant = Instant.fromEpochMilliseconds(1_700_000_000_000)

    @Test
    fun `GIVEN a session from an ID token sign in WHEN observing THEN emits it as a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.SignIn(provider = IDToken),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(signIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN an ID token sign in that just created the account WHEN observing THEN emits it as not a sign in`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = authenticated(
                    userId = USER_ID,
                    source = SessionSource.SignIn(provider = IDToken),
                    createdAt = createdAt,
                    lastSignInAt = createdAt + 1.seconds,
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
        }

    @Test
    fun `GIVEN an ID token sign in to an account created days before WHEN observing THEN emits it as a sign in`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = authenticated(
                    userId = USER_ID,
                    source = SessionSource.SignIn(provider = IDToken),
                    createdAt = createdAt,
                    lastSignInAt = createdAt + 3.days,
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf<AuthenticatedSession?>(signIn(userId = USER_ID)), emissions)
        }

    @Test
    fun `GIVEN a session from the OAuth code exchange WHEN observing THEN emits it as a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.External,
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(signIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a session restored from storage WHEN observing THEN emits it as not a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.Storage,
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a refreshed session WHEN observing THEN emits it as not a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.Refresh(oldSession = userSession(userId = USER_ID)),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a session from a sign up WHEN observing THEN emits it as not a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.SignUp(provider = Email),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a session from an anonymous sign in WHEN observing THEN emits it as not a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.AnonymousSignIn,
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a session from an unknown source WHEN observing THEN emits it as not a sign in`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.Unknown,
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN nobody signed in WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(initialStatus = SessionStatus.NotAuthenticated())

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(null), emissions)
    }

    @Test
    fun `GIVEN an authenticated status without a user WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            initialStatus = SessionStatus.Authenticated(
                session = userSession(userId = null),
                source = SessionSource.SignIn(provider = IDToken),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(null), emissions)
    }

    @Test
    fun `GIVEN a signed in user WHEN the token is refreshed THEN does not emit again`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.SignIn(provider = IDToken),
                accessToken = "token-a",
            ),
        )
        runCurrent()

        // When
        sessionStatus.value = authenticated(
            userId = USER_ID,
            source = SessionSource.Refresh(oldSession = userSession(userId = USER_ID)),
            accessToken = "token-b",
        )
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(signIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a signed in user WHEN the user is updated THEN does not emit again`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.SignIn(provider = IDToken),
                accessToken = "token-a",
            ),
        )
        runCurrent()

        // When
        sessionStatus.value = authenticated(
            userId = USER_ID,
            source = SessionSource.UserChanged(oldSession = userSession(userId = USER_ID)),
            accessToken = "token-b",
        )
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(signIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a session restored from storage WHEN the token is refreshed THEN does not emit again`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.Storage,
                accessToken = "token-a",
            ),
        )
        runCurrent()

        // When
        sessionStatus.value = authenticated(
            userId = USER_ID,
            source = SessionSource.Refresh(oldSession = userSession(userId = USER_ID)),
            accessToken = "token-b",
        )
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(notSignIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a signed in user WHEN signing out THEN emits null`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.SignIn(provider = IDToken),
            ),
        )
        runCurrent()

        // When
        sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = true)
        runCurrent()

        // Then
        assertEquals(listOf(signIn(userId = USER_ID), null), emissions)
    }

    @Test
    fun `GIVEN nobody signed in WHEN a user signs in THEN emits the new session as a sign in`() = runTest {
        // Given
        prepareScenario(initialStatus = SessionStatus.NotAuthenticated())
        runCurrent()

        // When
        sessionStatus.value = authenticated(
            userId = USER_ID,
            source = SessionSource.SignIn(provider = IDToken),
        )
        runCurrent()

        // Then
        assertEquals(listOf(null, signIn(userId = USER_ID)), emissions)
    }

    @Test
    fun `GIVEN a signed in user WHEN another account signs in THEN emits the new session`() = runTest {
        // Given
        prepareScenario(
            initialStatus = authenticated(
                userId = USER_ID,
                source = SessionSource.Storage,
            ),
        )
        runCurrent()

        // When
        sessionStatus.value = authenticated(
            userId = OTHER_USER_ID,
            source = SessionSource.SignIn(provider = IDToken),
        )
        runCurrent()

        // Then
        assertEquals(
            listOf<AuthenticatedSession?>(
                notSignIn(userId = USER_ID),
                signIn(userId = OTHER_USER_ID),
            ),
            emissions,
        )
    }

    @Test
    fun `GIVEN nobody signed in WHEN still not authenticated THEN does not emit null again`() = runTest {
        // Given
        prepareScenario(initialStatus = SessionStatus.NotAuthenticated())
        runCurrent()

        // When
        sessionStatus.value = SessionStatus.Initializing
        runCurrent()

        // Then
        assertEquals(listOf<AuthenticatedSession?>(null), emissions)
    }

    private fun signIn(userId: String): AuthenticatedSession = AuthenticatedSession(
        userId = userId,
        isSignIn = true,
    )

    private fun notSignIn(userId: String): AuthenticatedSession = AuthenticatedSession(
        userId = userId,
        isSignIn = false,
    )

    private fun authenticated(
        userId: String,
        source: SessionSource,
        accessToken: String = "",
        createdAt: Instant? = null,
        lastSignInAt: Instant? = null,
    ): SessionStatus.Authenticated = SessionStatus.Authenticated(
        session = userSession(
            userId = userId,
            accessToken = accessToken,
            createdAt = createdAt,
            lastSignInAt = lastSignInAt,
        ),
        source = source,
    )

    private fun userSession(
        userId: String?,
        accessToken: String = "",
        createdAt: Instant? = null,
        lastSignInAt: Instant? = null,
    ): UserSession = UserSession(
        accessToken = accessToken,
        refreshToken = "",
        expiresIn = 0,
        tokenType = "",
        user = userId?.let { id ->
            UserInfo(
                aud = "",
                id = id,
                createdAt = createdAt,
                lastSignInAt = lastSignInAt,
            )
        },
    )

    private fun TestScope.prepareScenario(initialStatus: SessionStatus) {
        sessionStatus = MutableStateFlow(initialStatus)
        val useCase = ObserveAuthenticatedSessionUseCase(sessionStatus = sessionStatus)
        emissions = mutableListOf<AuthenticatedSession?>().also { collected ->
            backgroundScope.launch { useCase().collect { collected += it } }
        }
    }

    private companion object {
        const val USER_ID = "user-1"
        const val OTHER_USER_ID = "user-2"
    }
}
