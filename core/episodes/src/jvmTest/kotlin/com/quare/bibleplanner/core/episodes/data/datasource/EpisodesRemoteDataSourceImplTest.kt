package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodesRemoteDataSourceImplTest {
    private val audio = ByteArray(200 * 1024) { index -> (index % 251).toByte() }
    private lateinit var dataSource: EpisodesRemoteDataSourceImpl
    private lateinit var requestedUrls: MutableList<String>

    @Test
    fun `GIVEN a file WHEN downloading it THEN writes its whole body to the destination`() = runTest {
        // Given
        prepareScenario(respond = { respondAudio(contentLength = audio.size.toLong()) })
        val destination = Buffer()

        // When
        dataSource.downloadFile(
            url = AUDIO_URL,
            destination = destination,
            onBytes = { _, _ -> },
        )

        // Then
        assertContentEquals(audio, destination.readByteArray())
        assertEquals(listOf(AUDIO_URL), requestedUrls)
    }

    @Test
    fun `GIVEN a file with a known size WHEN downloading it THEN reports growing bytes up to its announced size`() =
        runTest {
            // Given
            prepareScenario(respond = { respondAudio(contentLength = audio.size.toLong()) })
            val reports = mutableListOf<Pair<Long, Long?>>()

            // When
            dataSource.downloadFile(
                url = AUDIO_URL,
                destination = Buffer(),
                onBytes = { written, expected -> reports += written to expected },
            )

            // Then
            assertTrue(reports.size > 1, reports.toString())
            assertEquals(reports.map { report -> report.first }.sorted(), reports.map { report -> report.first })
            assertEquals(audio.size.toLong() to audio.size.toLong(), reports.last())
            assertTrue(reports.all { report -> report.second == audio.size.toLong() }, reports.toString())
        }

    @Test
    fun `GIVEN a file without a size WHEN downloading it THEN reports the bytes with no expected size`() = runTest {
        // Given
        prepareScenario(respond = { respondAudio(contentLength = null) })
        val reports = mutableListOf<Pair<Long, Long?>>()

        // When
        dataSource.downloadFile(
            url = AUDIO_URL,
            destination = Buffer(),
            onBytes = { written, expected -> reports += written to expected },
        )

        // Then
        assertEquals(audio.size.toLong(), reports.last().first)
        assertTrue(reports.all { report -> report.second == null }, reports.toString())
    }

    @Test
    fun `GIVEN a compressed file WHEN downloading it THEN reports no expected size`() = runTest {
        // Given
        prepareScenario(
            respond = {
                respond(
                    content = audio,
                    status = HttpStatusCode.OK,
                    headers = headersOf(
                        HttpHeaders.ContentLength to listOf("1000"),
                        HttpHeaders.ContentEncoding to listOf("identity"),
                    ),
                )
            },
        )
        val reports = mutableListOf<Pair<Long, Long?>>()

        // When
        dataSource.downloadFile(
            url = AUDIO_URL,
            destination = Buffer(),
            onBytes = { written, expected -> reports += written to expected },
        )

        // Then
        assertNull(reports.last().second)
    }

    @Test
    fun `GIVEN the Worker answers an error WHEN downloading a file THEN fails with its status`() = runTest {
        // Given
        prepareScenario(
            respond = {
                respond(
                    content = "",
                    status = HttpStatusCode.NotFound,
                )
            },
        )
        val destination = Buffer()

        // When
        val result = runCatching {
            dataSource.downloadFile(
                url = AUDIO_URL,
                destination = destination,
                onBytes = { _, _ -> },
            )
        }

        // Then
        val error = assertIs<EpisodeDownloadException>(result.exceptionOrNull())
        assertEquals(404, error.statusCode)
        assertEquals(0L, destination.size)
    }

    @Test
    fun `GIVEN a body shorter than announced WHEN downloading a file THEN fails as a cut connection`() = runTest {
        // Given
        prepareScenario(respond = { respondAudio(contentLength = audio.size.toLong() + 1_000) })

        // When
        val result = runCatching {
            dataSource.downloadFile(
                url = AUDIO_URL,
                destination = Buffer(),
                onBytes = { _, _ -> },
            )
        }

        // Then
        assertIs<IOException>(result.exceptionOrNull())
    }

    private fun MockRequestHandleScope.respondAudio(contentLength: Long?): HttpResponseData = respond(
        content = audio,
        status = HttpStatusCode.OK,
        headers = contentLength
            ?.let { length -> headersOf(HttpHeaders.ContentLength, length.toString()) }
            ?: headersOf(),
    )

    private fun prepareScenario(respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
        requestedUrls = mutableListOf()
        val recorded = requestedUrls
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Unconfined
                reuseHandlers = true
                addHandler { request ->
                    recorded += request.url.toString()
                    respond(request)
                }
            },
        )
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = engine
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
        dataSource = EpisodesRemoteDataSourceImpl(
            functions = client.functions,
            httpClient = HttpClient(engine),
            appCheckTokenProvider = { null },
            freshSessionRunner = FreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = { RemoteSessionState.ACTIVE },
                currentTimestampProvider = { 0L },
            ),
            json = Json { ignoreUnknownKeys = true },
        )
    }

    private companion object {
        const val AUDIO_URL = "https://media.test/podcasts/genesis/01/v1/en/audio.m4a?grant=tok"
    }
}
