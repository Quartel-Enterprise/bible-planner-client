package com.quare.bibleplanner.core.user.data.session

import com.quare.bibleplanner.core.user.domain.usecase.impl.CheckRemoteSessionStateUseCase
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(SupabaseInternal::class)
internal class BackgroundSessionImplTest {
    private val now = Instant.parse("2026-12-23T12:00:00Z")
    private val validSession = createSession(expiresIn = 1.hours)
    private val expiredSession = createSession(expiresIn = -1.hours)
    private val renewalCount = AtomicInteger()
    private lateinit var auth: Auth
    private lateinit var storage: CountingSessionManager
    private lateinit var backgroundSession: BackgroundSessionImpl

    @Test
    fun `GIVEN a held valid session WHEN preparing THEN keeps it without loading or renewing`() = runTest {
        // Given
        prepareScenario(
            status = SessionStatus.Authenticated(validSession),
            savedSession = validSession,
        )

        // When
        val isPrepared = backgroundSession.prepare()

        // Then
        assertTrue(isPrepared)
        assertEquals(ACCESS_TOKEN, auth.currentAccessTokenOrNull())
        assertEquals(0, storage.loadCount)
        assertEquals(0, renewalCount.get())
    }

    @Test
    fun `GIVEN a session the client dropped WHEN preparing THEN loads the saved one and holds it`() = runTest {
        // Given
        prepareScenario(
            status = SessionStatus.Initializing,
            savedSession = validSession,
        )

        // When
        val isPrepared = backgroundSession.prepare()

        // Then
        assertTrue(isPrepared)
        assertTrue(backgroundSession.isHeld())
        assertEquals(ACCESS_TOKEN, auth.currentAccessTokenOrNull())
        assertEquals(0, renewalCount.get())
    }

    @Test
    fun `GIVEN a session the client dropped WHEN asking if it is held THEN it is not`() = runTest {
        // Given
        prepareScenario(
            status = SessionStatus.Initializing,
            savedSession = validSession,
        )

        // When
        val isHeld = backgroundSession.isHeld()

        // Then
        assertFalse(isHeld)
    }

    @Test
    fun `GIVEN no saved session WHEN preparing THEN there is none to work with`() = runTest {
        // Given
        prepareScenario(
            status = SessionStatus.Initializing,
            savedSession = null,
        )

        // When
        val isPrepared = backgroundSession.prepare()

        // Then
        assertFalse(isPrepared)
        assertFalse(backgroundSession.isHeld())
    }

    @Test
    fun `GIVEN a saved session that expired WHEN preparing THEN renews it first`() = runTest {
        // Given
        prepareScenario(
            status = SessionStatus.Initializing,
            savedSession = expiredSession,
        )

        // When
        val isPrepared = backgroundSession.prepare()

        // Then
        assertTrue(isPrepared)
        assertEquals(RENEWED_ACCESS_TOKEN, auth.currentAccessTokenOrNull())
        assertEquals(1, renewalCount.get())
    }

    @Test
    fun `GIVEN an expired session the server refuses to renew WHEN preparing THEN there is none to work with`() =
        runTest {
            // Given
            prepareScenario(
                status = SessionStatus.Initializing,
                savedSession = expiredSession,
                renew = {
                    respondJson(
                        status = HttpStatusCode.BadRequest,
                        body = REFUSED_RENEWAL,
                    )
                },
            )

            // When
            val isPrepared = backgroundSession.prepare()

            // Then
            assertFalse(isPrepared)
        }

    // The renewal is left to the calls that follow, whose own errors say that there is no connection.
    @Test
    fun `GIVEN an expired session and no connection WHEN preparing THEN keeps the session instead of throwing`() =
        runTest {
            // Given
            prepareScenario(
                status = SessionStatus.Initializing,
                savedSession = expiredSession,
                renew = { throw IOException("offline") },
            )

            // When
            val isPrepared = backgroundSession.prepare()

            // Then
            assertEquals(1, renewalCount.get())
            assertTrue(isPrepared)
            assertEquals(ACCESS_TOKEN, auth.currentAccessTokenOrNull())
        }

    @Test
    fun `GIVEN a session whose refresh failed WHEN preparing THEN leaves its retry to the client`() = runTest {
        // Given
        prepareScenario(
            status = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(Exception("offline"))),
            savedSession = validSession,
        )

        // When
        val isPrepared = backgroundSession.prepare()

        // Then
        assertFalse(isPrepared)
        assertEquals(0, storage.loadCount)
        assertEquals(0, renewalCount.get())
    }

    @Test
    fun `GIVEN a renewal still being sent WHEN the caller is cancelled THEN the cancellation propagates`() = runTest {
        // Given
        val renewalStarted = CompletableDeferred<Unit>()
        var outcome: Result<Boolean>? = null
        prepareScenario(
            status = SessionStatus.Initializing,
            savedSession = expiredSession,
            renew = {
                renewalStarted.complete(Unit)
                awaitCancellation()
            },
        )
        val preparation = launch { outcome = runCatching { backgroundSession.prepare() } }
        renewalStarted.await()

        // When
        preparation.cancel()
        preparation.join()

        // Then
        assertIs<CancellationException>(outcome?.exceptionOrNull())
    }

    @Test
    fun `GIVEN a signed in client WHEN it drops and loads its session THEN observers see it go and come back`() =
        runTest {
            // Given
            prepareScenario(
                status = SessionStatus.Authenticated(validSession),
                savedSession = validSession,
            )
            val states = mutableListOf<Boolean>()
            backgroundScope.launch(
                Dispatchers.Unconfined,
            ) { backgroundSession.observeIsHeld().collect { states += it } }

            // When
            auth.setSessionStatus(SessionStatus.Initializing)
            backgroundSession.prepare()

            // Then
            assertEquals(listOf(true, false, true), states)
        }

    private fun createSession(expiresIn: Duration): UserSession = UserSession(
        accessToken = ACCESS_TOKEN,
        refreshToken = "refresh-token",
        expiresIn = 3600,
        tokenType = "bearer",
        user = UserInfo(
            aud = "authenticated",
            id = "user-1",
        ),
        expiresAt = now + expiresIn,
    )

    private fun MockRequestHandleScope.respondJson(
        status: HttpStatusCode,
        body: String,
    ): HttpResponseData = respond(
        content = body,
        status = status,
        headers = headersOf(
            name = HttpHeaders.ContentType,
            value = "application/json",
        ),
    )

    private suspend fun prepareScenario(
        status: SessionStatus,
        savedSession: UserSession?,
        renew: suspend MockRequestHandleScope.() -> HttpResponseData = {
            respondJson(
                status = HttpStatusCode.OK,
                body = RENEWED_SESSION,
            )
        },
    ) {
        storage = CountingSessionManager(MemorySessionManager(savedSession))
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    addHandler {
                        renewalCount.incrementAndGet()
                        renew()
                    }
                },
            )
            install(Auth) {
                alwaysAutoRefresh = false
                autoLoadFromStorage = false
                enableLifecycleCallbacks = false
                sessionManager = storage
                codeVerifierCache = MemoryCodeVerifierCache()
            }
        }
        auth = client.auth
        // Auth's own start moves Initializing to NotAuthenticated, so the status under test is set after it.
        auth.awaitInitialization()
        auth.setSessionStatus(status)
        backgroundSession = BackgroundSessionImpl(
            auth = auth,
            freshSessionRunner = FreshSessionRunner(
                auth = auth,
                checkRemoteSessionState = CheckRemoteSessionStateUseCase(auth),
                currentTimestampProvider = { now.toEpochMilliseconds() },
            ),
        )
    }

    private companion object {
        const val ACCESS_TOKEN = "access-token"
        const val RENEWED_ACCESS_TOKEN = "new-token"
        const val RENEWED_SESSION =
            """{"access_token":"new-token","refresh_token":"new-refresh","expires_in":3600,"token_type":"bearer",""" +
                """"user":{"id":"user-1","aud":"authenticated"}}"""
        const val REFUSED_RENEWAL =
            """{"code":400,"error_code":"refresh_token_not_found","msg":"Invalid Refresh Token"}"""
    }
}

private class CountingSessionManager(
    private val delegate: SessionManager,
) : SessionManager by delegate {
    var loadCount = 0

    override suspend fun loadSession(): UserSession {
        loadCount++
        return delegate.loadSession()
    }
}
