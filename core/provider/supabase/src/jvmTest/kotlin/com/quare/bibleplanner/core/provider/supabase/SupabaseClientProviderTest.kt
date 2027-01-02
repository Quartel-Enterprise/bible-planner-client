package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.provider.supabase.functions.AppPlatform
import com.quare.bibleplanner.core.provider.supabase.functions.EdgeFunctionHeaders
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.seconds

internal class SupabaseClientProviderTest {
    private lateinit var sessionManager: MemorySessionManager
    private lateinit var client: SupabaseClient
    private val connectionOutcomeRecorder = FakeConnectionOutcomeRecorder()

    @BeforeTest
    fun setUp() {
        sessionManager = MemorySessionManager()
        client = getSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY,
            googleWebClientId = GOOGLE_WEB_CLIENT_ID,
            monitoredSessionManager = sessionManager,
            edgeFunctionHeaders = EdgeFunctionHeaders(
                appVersion = APP_VERSION,
                appPlatform = AppPlatform.DESKTOP,
                appCheckTokenProvider = { null },
                applicationScope = ApplicationScope(),
            ),
            connectionOutcomeRecorder = connectionOutcomeRecorder,
            engine = MockEngine {
                respond(
                    content = RATE_LIMITED,
                    status = HttpStatusCode.TooManyRequests,
                )
            },
        )
    }

    @AfterTest
    fun tearDown() {
        runTest {
            client.close()
        }
    }

    @Test
    fun `GIVEN the project credentials WHEN creating the client THEN points it at the project`() {
        // When
        val supabaseUrl = client.supabaseUrl
        val supabaseKey = client.supabaseKey

        // Then
        assertEquals("project.supabase.co", supabaseUrl)
        assertEquals(SUPABASE_KEY, supabaseKey)
    }

    @Test
    fun `GIVEN the app client WHEN creating it THEN installs every plugin the app relies on`() {
        // When
        val pluginManager = client.pluginManager

        // Then
        assertNotNull(pluginManager.getPluginOrNull(Auth))
        assertNotNull(pluginManager.getPluginOrNull(Storage))
        assertNotNull(pluginManager.getPluginOrNull(Postgrest))
        assertNotNull(pluginManager.getPluginOrNull(Functions))
        assertNotNull(pluginManager.getPluginOrNull(Realtime))
    }

    @Test
    fun `GIVEN the monitored session manager WHEN creating the client THEN auth stores sessions through it`() {
        // When
        val authSessionManager = client.auth.sessionManager

        // Then
        assertSame(sessionManager, authSessionManager)
    }

    @Test
    fun `GIVEN the app client WHEN creating it THEN uses the app timeouts and logs through kermit`() {
        // When
        val config = client.config

        // Then
        assertEquals(30.seconds, config.networkConfig.requestTimeout)
        assertEquals(10.seconds, client.realtime.config.heartbeatInterval)
        assertEquals(3.seconds, client.realtime.config.reconnectDelay)
        assertIs<KermitSupabaseLoggingProcessor>(
            config.loggingConfig.defaultLoggingFactory(config.loggingConfig.defaultLogLevel),
        )
    }

    @Test
    fun `GIVEN a rate limited server WHEN renewing the session THEN fails as a request and not as a refusal`() =
        runTest {
            // When
            val failure = assertFails { client.auth.refreshSession("refresh-token") }

            // Then
            assertIs<HttpRequestException>(failure)
            assertContains(failure.message.orEmpty(), "could not renew the session for now (status code 429)")
        }

    @Test
    fun `GIVEN a rate limited server WHEN renewing the session THEN records a server trouble and not a missing answer`() =
        runTest {
            // When
            assertFails { client.auth.refreshSession("refresh-token") }

            // Then
            assertEquals(1, connectionOutcomeRecorder.serverTroubleCount)
            assertEquals(0, connectionOutcomeRecorder.noAnswerCount)
        }

    private companion object {
        const val APP_VERSION = "2.16.0"
        const val RATE_LIMITED = """{"code":429,"error_code":"over_request_rate_limit","msg":"Too many requests"}"""
        const val SUPABASE_URL = "https://project.supabase.co"
        const val SUPABASE_KEY = "anon-key"
        const val GOOGLE_WEB_CLIENT_ID = "google-client-id"
    }
}
