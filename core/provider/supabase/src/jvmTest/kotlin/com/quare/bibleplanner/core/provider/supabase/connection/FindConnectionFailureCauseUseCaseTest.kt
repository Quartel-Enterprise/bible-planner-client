package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.ServerTroubleFailure
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.provider.supabase.testing.createFakeSupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.exceptions.UnknownRestException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(SupabaseInternal::class)
internal class FindConnectionFailureCauseUseCaseTest {
    private val now = Instant.parse("2027-01-01T22:00:00Z")
    private lateinit var auth: Auth
    private lateinit var findCause: FindConnectionFailureCauseUseCase

    @Test
    fun `GIVEN a server in trouble WHEN it answers an error THEN the server is the cause`() = runTest {
        // Given
        prepareScenario()

        // When
        val causes = listOf(500, 504, 544, 429).map { status -> findCause(createRestException(status)) }

        // Then
        assertEquals(List(causes.size) { ConnectionFailureCause.SERVER }, causes)
    }

    @Test
    fun `GIVEN a failure the server caused WHEN asking THEN the server is the cause`() = runTest {
        // Given
        prepareScenario()

        // When
        val cause = findCause(SessionFailure())

        // Then
        assertEquals(ConnectionFailureCause.SERVER, cause)
    }

    @Test
    fun `GIVEN a server error inside another failure WHEN asking THEN the server is the cause`() = runTest {
        // Given
        prepareScenario()

        // When
        val cause = findCause(IllegalStateException("The download stopped", createRestException(504)))

        // Then
        assertEquals(ConnectionFailureCause.SERVER, cause)
    }

    @Test
    fun `GIVEN a live session WHEN it is refused THEN the server is the cause`() = runTest {
        // Given
        prepareScenario(sessionExpiresIn = 1.hours)

        // When
        val cause = findCause(createRestException(UNAUTHORIZED))

        // Then
        assertEquals(ConnectionFailureCause.SERVER, cause)
    }

    @Test
    fun `GIVEN an expired session WHEN it is refused THEN the connection is not the cause`() = runTest {
        // Given
        prepareScenario(sessionExpiresIn = -1.hours)

        // When
        val cause = findCause(createRestException(UNAUTHORIZED))

        // Then
        assertNull(cause)
    }

    @Test
    fun `GIVEN nobody signed in WHEN the request is refused THEN the connection is not the cause`() = runTest {
        // Given
        prepareScenario()

        // When
        val cause = findCause(createRestException(UNAUTHORIZED))

        // Then
        assertNull(cause)
    }

    @Test
    fun `GIVEN requests nobody answered WHEN asking THEN the network diagnosis is the cause`() = runTest {
        // Given
        prepareScenario(diagnosis = ConnectionFailureCause.CAPTIVE_PORTAL)

        // When
        val causes = createMissingAnswers().map { failure -> findCause(failure) }

        // Then
        assertEquals(List(causes.size) { ConnectionFailureCause.CAPTIVE_PORTAL }, causes)
    }

    @Test
    fun `GIVEN a failure of another kind WHEN asking THEN the connection is not the cause`() = runTest {
        // Given
        prepareScenario()

        // When
        val causes = listOf(IllegalStateException("boom"), createRestException(404)).map { findCause(it) }

        // Then
        assertEquals(listOf(null, null), causes)
    }

    private fun createMissingAnswers(): List<Throwable> = listOf(
        IOException("reset"),
        HttpRequestTimeoutException(
            url = URL,
            timeoutMillis = 1_000,
        ),
        IllegalStateException("The stream stalled", IOException("closed")),
    )

    private suspend fun createRestException(status: Int): UnknownRestException = UnknownRestException(
        error = "error",
        response = HttpClient(
            MockEngine {
                respond(
                    content = "",
                    status = HttpStatusCode.fromValue(status),
                )
            },
        ).get(URL),
    )

    private fun prepareScenario(
        sessionExpiresIn: Duration? = null,
        diagnosis: ConnectionFailureCause = ConnectionFailureCause.UNCONFIRMED,
    ) {
        auth = createFakeSupabaseClient(
            supabaseUrl = URL,
            supabaseKey = "key",
            engine = MockEngine { respond(content = "") },
            sessionManager = MemorySessionManager(),
        ).auth
        sessionExpiresIn?.let { expiresIn ->
            auth.setSessionStatus(
                SessionStatus.Authenticated(
                    UserSession(
                        accessToken = "access-token",
                        refreshToken = "refresh-token",
                        expiresIn = 3_600,
                        tokenType = "bearer",
                        user = null,
                        expiresAt = now + expiresIn,
                    ),
                ),
            )
        }
        findCause = FindConnectionFailureCauseUseCase(
            diagnoseMissingAnswer = { diagnosis },
            auth = auth,
            currentTimestampProvider = { now.toEpochMilliseconds() },
        )
    }

    private companion object {
        const val URL = "https://project.example"
        const val UNAUTHORIZED = 401
    }
}

private class SessionFailure :
    IllegalStateException("The session could not be renewed"),
    ServerTroubleFailure
