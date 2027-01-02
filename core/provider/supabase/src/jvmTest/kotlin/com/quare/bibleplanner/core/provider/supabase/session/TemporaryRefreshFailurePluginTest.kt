package com.quare.bibleplanner.core.provider.supabase.session

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class TemporaryRefreshFailurePluginTest {
    private val statusTimeout: Duration = 5.seconds
    private val neverRetried: Duration = 1.hours
    private val soon: Duration = 10.milliseconds
    private val rateLimited =
        429 to """{"code":429,"error_code":"over_request_rate_limit","msg":"Too many requests"}"""
    private val requestTimeout = 408 to """{"code":408,"msg":"Request timed out"}"""
    private val databaseTimeout = 544 to """{"code":544,"msg":"Database connection timed out"}"""
    private val revoked =
        400 to """{"code":400,"error_code":"refresh_token_not_found","msg":"Invalid Refresh Token"}"""
    private val renewed =
        200 to """{"access_token":"new-token","refresh_token":"new-refresh","expires_in":3600,"token_type":"bearer"}"""
    private lateinit var sessionManager: MemorySessionManager
    private lateinit var client: SupabaseClient
    private lateinit var logWriter: RefreshFailureLogWriter

    @BeforeTest
    fun setUp() {
        logWriter = RefreshFailureLogWriter()
        Logger.setLogWriters(logWriter)
    }

    @AfterTest
    fun tearDown() {
        Logger.setLogWriters(platformLogWriter())
        runTest {
            client.close()
        }
    }

    @Test
    fun `GIVEN a rate limited renewal WHEN the stored session has expired THEN keeps the session`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(rateLimited),
            retryDelay = neverRetried,
        )

        // When
        val status = awaitStatus { it !is SessionStatus.Initializing }

        // Then
        assertIs<SessionStatus.RefreshFailure>(status)
        assertEquals(STORED_REFRESH_TOKEN, sessionManager.loadSession().refreshToken)
    }

    @Test
    fun `GIVEN a database that times out WHEN the stored session has expired THEN keeps the session`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(databaseTimeout),
            retryDelay = neverRetried,
        )

        // When
        val status = awaitStatus { it !is SessionStatus.Initializing }

        // Then
        assertIs<SessionStatus.RefreshFailure>(status)
        assertEquals(STORED_REFRESH_TOKEN, sessionManager.loadSession().refreshToken)
    }

    @Test
    fun `GIVEN a renewal the server gave up on WHEN the stored session has expired THEN keeps the session`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(requestTimeout),
            retryDelay = neverRetried,
        )

        // When
        val status = awaitStatus { it !is SessionStatus.Initializing }

        // Then
        assertIs<SessionStatus.RefreshFailure>(status)
        assertEquals(STORED_REFRESH_TOKEN, sessionManager.loadSession().refreshToken)
    }

    @Test
    fun `GIVEN temporary failures WHEN the server recovers THEN the session is renewed by itself`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(rateLimited, databaseTimeout, renewed),
            retryDelay = soon,
        )

        // When
        val status = awaitStatus { it is SessionStatus.Authenticated || it is SessionStatus.NotAuthenticated }

        // Then
        assertIs<SessionStatus.Authenticated>(status)
        assertEquals("new-refresh", sessionManager.loadSession().refreshToken)
    }

    @Test
    fun `GIVEN two outages WHEN renewals keep failing in each THEN reports an error once per outage`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(rateLimited, databaseTimeout, renewed, databaseTimeout),
            retryDelay = soon,
        )
        awaitStatus { it is SessionStatus.Authenticated }

        // When
        assertFails { client.auth.refreshSession("new-refresh") }

        // Then
        assertEquals(listOf(Severity.Error, Severity.Warn, Severity.Error), logWriter.severities)
    }

    @Test
    fun `GIVEN a revoked session WHEN the server answers after a temporary failure THEN the session ends`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(rateLimited, revoked),
            retryDelay = soon,
        )

        // When
        val status = awaitStatus { it is SessionStatus.Authenticated || it is SessionStatus.NotAuthenticated }

        // Then
        assertIs<SessionStatus.NotAuthenticated>(status)
    }

    @Test
    fun `GIVEN a rate limited sign-in WHEN signing in THEN the refusal of the server goes on as it is`() = runTest {
        // Given
        prepareScenario(
            answers = listOf(revoked, rateLimited),
            retryDelay = neverRetried,
        )
        awaitStatus { it is SessionStatus.NotAuthenticated }

        // When
        val failure = assertFailsWith<RestException> {
            client.auth.signInWith(Email) {
                email = "someone@example.com"
                password = "password"
            }
        }

        // Then
        assertEquals(HttpStatusCode.TooManyRequests.value, failure.statusCode)
    }

    // Why: Auth renews the stored session in a scope of its own, outside runTest's clock.
    private suspend fun awaitStatus(predicate: (SessionStatus) -> Boolean): SessionStatus =
        withContext(Dispatchers.Default) {
            withTimeout(statusTimeout) {
                client.auth.sessionStatus.first(predicate)
            }
        }

    @OptIn(SupabaseInternal::class)
    private fun prepareScenario(
        answers: List<Pair<Int, String>>,
        retryDelay: Duration,
    ) {
        sessionManager = MemorySessionManager(
            UserSession(
                accessToken = "access-token",
                refreshToken = STORED_REFRESH_TOKEN,
                expiresIn = 3600,
                tokenType = "bearer",
                expiresAt = Clock.System.now() - 1.hours,
            ),
        )
        val remainingAnswers = ArrayDeque(answers)
        client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine {
                val (status, body) = remainingAnswers.removeFirst()
                respond(
                    content = body,
                    status = HttpStatusCode.fromValue(status),
                    headers = headersOf(
                        name = HttpHeaders.ContentType,
                        value = "application/json",
                    ),
                )
            }
            httpConfig {
                install(TemporaryRefreshFailurePlugin)
            }
            install(Auth) {
                this.retryDelay = retryDelay
                sessionManager = this@TemporaryRefreshFailurePluginTest.sessionManager
                codeVerifierCache = MemoryCodeVerifierCache()
            }
        }
    }

    private companion object {
        const val STORED_REFRESH_TOKEN = "refresh-token"
    }
}

private class RefreshFailureLogWriter : LogWriter() {
    val severities = CopyOnWriteArrayList<Severity>()

    override fun log(
        severity: Severity,
        message: String,
        tag: String,
        throwable: Throwable?,
    ) {
        if (throwable is TemporaryRefreshFailureException) severities += severity
    }
}
