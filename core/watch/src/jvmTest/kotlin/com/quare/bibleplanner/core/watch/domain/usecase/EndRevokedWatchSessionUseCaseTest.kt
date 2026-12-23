package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class EndRevokedWatchSessionUseCaseTest {
    private lateinit var supabaseClient: SupabaseClient
    private lateinit var useCase: EndRevokedWatchSessionUseCase

    @AfterTest
    fun tearDown() {
        runTest { supabaseClient.close() }
    }

    @Test
    fun `GIVEN a session the server ended WHEN this device is gone THEN signs out and leaves realtime`() = runTest {
        // Given
        prepareScenario(remoteStates = listOf(RemoteSessionState.REVOKED))

        // When
        useCase()

        // Then
        assertIs<SessionStatus.NotAuthenticated>(supabaseClient.auth.sessionStatus.value)
        assertTrue(supabaseClient.realtime.subscriptions.isEmpty())
    }

    @Test
    fun `GIVEN a session that still works WHEN this device is gone THEN stays signed in`() = runTest {
        // Given
        prepareScenario(remoteStates = listOf(RemoteSessionState.ACTIVE))

        // When
        useCase()

        // Then
        assertIs<SessionStatus.Authenticated>(supabaseClient.auth.sessionStatus.value)
    }

    @Test
    fun `GIVEN a server that cannot be asked WHEN this device is gone THEN stays signed in`() = runTest {
        // Given
        prepareScenario(remoteStates = listOf(RemoteSessionState.UNKNOWN))

        // When
        useCase()

        // Then
        assertIs<SessionStatus.Authenticated>(supabaseClient.auth.sessionStatus.value)
    }

    @Test
    fun `GIVEN a device gone by mistake once WHEN it is signed out for real later THEN signs out`() = runTest {
        // Given
        prepareScenario(remoteStates = listOf(RemoteSessionState.ACTIVE, RemoteSessionState.REVOKED))

        // When
        useCase()

        // Then
        assertIs<SessionStatus.NotAuthenticated>(supabaseClient.auth.sessionStatus.value)
    }

    @Test
    fun `GIVEN a revoked session WHEN the server fails to close it THEN the watch is signed out anyway`() = runTest {
        // Given
        prepareScenario(
            remoteStates = listOf(RemoteSessionState.REVOKED),
            signOutStatus = HttpStatusCode.InternalServerError,
        )

        // When
        useCase()

        // Then
        assertIs<SessionStatus.NotAuthenticated>(supabaseClient.auth.sessionStatus.value)
    }

    @Test
    fun `GIVEN a revoked session WHEN realtime cannot be left THEN the watch is signed out anyway`() = runTest {
        // Given
        prepareScenario(
            remoteStates = listOf(RemoteSessionState.REVOKED),
            isRealtimeStuck = true,
        )

        // When
        useCase()

        // Then
        assertIs<SessionStatus.NotAuthenticated>(supabaseClient.auth.sessionStatus.value)
    }

    private suspend fun prepareScenario(
        remoteStates: List<RemoteSessionState>,
        signOutStatus: HttpStatusCode = HttpStatusCode.NoContent,
        isRealtimeStuck: Boolean = false,
    ) {
        supabaseClient = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    addHandler {
                        respond(
                            content = "{}",
                            status = signOutStatus,
                            headers = headersOf(
                                name = HttpHeaders.ContentType,
                                value = "application/json",
                            ),
                        )
                    }
                },
            )
            install(Auth) {
                sessionManager = MemorySessionManager()
                codeVerifierCache = MemoryCodeVerifierCache()
                autoLoadFromStorage = false
                alwaysAutoRefresh = false
            }
            install(Realtime)
        }
        // Auth's background setupPlatform() moves Initializing to NotAuthenticated and can overwrite an imported session.
        supabaseClient.auth.awaitInitialization()
        supabaseClient.auth.importSession(
            session = UserSession(
                accessToken = "access-token",
                refreshToken = "refresh-token",
                expiresIn = 3600,
                tokenType = "bearer",
                user = UserInfo(
                    aud = "authenticated",
                    id = "user-1",
                ),
            ),
            autoRefresh = false,
        )
        supabaseClient.realtime.channel("devices")
        val remainingStates = remoteStates.iterator()
        useCase = EndRevokedWatchSessionUseCase(
            observeCurrentDeviceRevoked = { remoteStates.asFlow().map { } },
            checkRemoteSessionState = { remainingStates.next() },
            auth = supabaseClient.auth,
            realtime = if (isRealtimeStuck) StuckRealtime(supabaseClient.realtime) else supabaseClient.realtime,
        )
    }
}

private class StuckRealtime(
    realtime: Realtime,
) : Realtime by realtime {
    override suspend fun removeAllChannels() {
        error("The channels did not close")
    }
}
