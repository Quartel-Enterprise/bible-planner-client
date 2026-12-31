package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.mapper.createCoversJson
import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.supabase.testing.respondJson
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class AppCheckCoverFilesSourceTest {
    private lateinit var source: AppCheckCoverFilesSource
    private lateinit var requests: MutableList<HttpRequestData>
    private lateinit var bodies: MutableList<String>

    @Test
    fun `GIVEN a signed out person WHEN asking for the files THEN sends the App Check token and the action`() =
        runTest {
            // Given
            prepareScenario()

            // When
            source.fetchLatest()

            // Then
            assertEquals("/functions/v1/get-episode-access", requests.single().url.encodedPath)
            assertEquals("app-check-token", requests.single().headers["x-firebase-appcheck"])
            assertEquals("""{"action":"covers"}""", bodies.single())
        }

    @Test
    fun `GIVEN an answer with a grant WHEN asking for the files THEN tells the version and when the grant ends`() =
        runTest {
            // Given
            prepareScenario(
                answer = """{"base_url":"$BASE_URL","grant":"tok","expires_at":"2026-12-31T10:00:00Z","new":1}""",
            )

            // When
            val location = source.fetchLatest()

            // Then
            assertEquals(
                CoverFilesLocation(
                    version = "v3",
                    baseUrl = BASE_URL,
                    grant = "tok",
                    expiresAtEpochMillis = Instant.parse("2026-12-31T10:00:00Z").toEpochMilliseconds(),
                ),
                location,
            )
        }

    @Test
    fun `GIVEN a public address WHEN asking for the files THEN there is no grant and no end`() = runTest {
        // Given
        prepareScenario(answer = """{"base_url":"https://media.test/art/v12"}""")

        // When
        val location = source.fetchLatest()

        // Then
        assertEquals(
            CoverFilesLocation(
                version = "v12",
                baseUrl = "https://media.test/art/v12",
                grant = null,
                expiresAtEpochMillis = null,
            ),
            location,
        )
    }

    @Test
    fun `GIVEN an address with no version WHEN asking for the files THEN fails`() = runTest {
        // Given
        prepareScenario(answer = """{"base_url":"https://media.test/art/.."}""")

        // When
        val result = runCatching { source.fetchLatest() }

        // Then
        assertTrue(result.isFailure)
    }

    @Test
    fun `GIVEN no App Check token WHEN asking for the files THEN fails with no request`() = runTest {
        // Given
        prepareScenario(tokenProvider = { null })

        // When
        val result = runCatching { source.fetchLatest() }

        // Then
        assertTrue(result.isFailure)
        assertEquals(0, requests.size)
    }

    @Test
    fun `GIVEN an App Check that never answers WHEN asking for the files THEN gives up after ten seconds`() = runTest {
        // Given
        prepareScenario(tokenProvider = { awaitCancellation() })

        // When
        val result = runCatching { source.fetchLatest() }

        // Then
        assertTrue(result.isFailure)
        assertEquals(0, requests.size)
        assertEquals(10_000L, currentTime)
    }

    private fun TestScope.prepareScenario(
        answer: String = """{"base_url":"$BASE_URL"}""",
        tokenProvider: AppCheckTokenProvider = AppCheckTokenProvider { "app-check-token" },
    ) {
        requests = mutableListOf()
        bodies = mutableListOf()
        val recordedRequests = requests
        val recordedBodies = bodies
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    reuseHandlers = true
                    addHandler { request ->
                        recordedRequests += request
                        recordedBodies += request.body.toByteArray().decodeToString()
                        respondJson(answer)
                    }
                },
            )
            install(Auth) {
                alwaysAutoRefresh = false
                autoLoadFromStorage = false
                autoSaveToStorage = false
                enableLifecycleCallbacks = false
                sessionManager = MemorySessionManager()
                codeVerifierCache = MemoryCodeVerifierCache()
            }
            install(Functions)
        }
        source = AppCheckCoverFilesSource(
            functions = client.functions,
            appCheckTokenProvider = tokenProvider,
            applicationScope = ApplicationScope(
                CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler)),
            ),
            json = createCoversJson(),
        )
    }

    private companion object {
        const val BASE_URL = "https://media.test/art/v3/"
    }
}
