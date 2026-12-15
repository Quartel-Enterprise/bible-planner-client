package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.data.mapper.createEpisodesJson
import com.quare.bibleplanner.core.provider.supabase.testing.respondJson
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
    private lateinit var requestedRanges: MutableList<String?>
    private lateinit var mediaOrigin: EpisodeMediaOrigin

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

    @Test
    fun `GIVEN no kept bytes WHEN downloading a resumable file THEN asks for the whole file and starts it over`() =
        runTest {
            // Given
            prepareScenario(respond = { respondAudio(contentLength = audio.size.toLong()) })
            val destination = Buffer()
            val opened = mutableListOf<Boolean>()

            // When
            dataSource.downloadResumableFile(
                url = AUDIO_URL,
                offset = 0,
                openSink = { isAppended -> destination.also { opened += isAppended } },
                onBytes = { _, _ -> },
            )

            // Then
            assertEquals(listOf<String?>(null), requestedRanges)
            assertEquals(listOf(false), opened)
            assertContentEquals(audio, destination.readByteArray())
        }

    @Test
    fun `GIVEN kept bytes WHEN downloading a resumable file THEN asks only for the rest`() = runTest {
        // Given
        prepareScenario(respond = { respondPartialAudio() })

        // When
        dataSource.downloadResumableFile(
            url = AUDIO_URL,
            offset = KEPT_BYTES,
            openSink = { Buffer() },
            onBytes = { _, _ -> },
        )

        // Then
        assertEquals(listOf<String?>("bytes=$KEPT_BYTES-"), requestedRanges)
    }

    @Test
    fun `GIVEN a server that continues the kept bytes WHEN downloading THEN appends the rest`() = runTest {
        // Given
        prepareScenario(respond = { respondPartialAudio() })
        val destination = Buffer()
        val opened = mutableListOf<Boolean>()

        // When
        dataSource.downloadResumableFile(
            url = AUDIO_URL,
            offset = KEPT_BYTES,
            openSink = { isAppended -> destination.also { opened += isAppended } },
            onBytes = { _, _ -> },
        )

        // Then
        assertEquals(listOf(true), opened)
        assertContentEquals(audio.copyOfRange(KEPT_BYTES.toInt(), audio.size), destination.readByteArray())
    }

    @Test
    fun `GIVEN a server that continues the kept bytes WHEN downloading THEN counts the whole file`() = runTest {
        // Given
        prepareScenario(respond = { respondPartialAudio() })
        val reports = mutableListOf<Pair<Long, Long?>>()

        // When
        dataSource.downloadResumableFile(
            url = AUDIO_URL,
            offset = KEPT_BYTES,
            openSink = { Buffer() },
            onBytes = { written, expected -> reports += written to expected },
        )

        // Then
        assertEquals(audio.size.toLong() to audio.size.toLong(), reports.last())
        assertTrue(reports.all { (written, _) -> written >= KEPT_BYTES }, reports.toString())
    }

    @Test
    fun `GIVEN a server that ignores the range WHEN downloading THEN starts the file over and counts from 0`() =
        runTest {
            // Given
            prepareScenario(respond = { respondAudio(contentLength = audio.size.toLong()) })
            val destination = Buffer()
            val opened = mutableListOf<Boolean>()
            val reports = mutableListOf<Pair<Long, Long?>>()

            // When
            dataSource.downloadResumableFile(
                url = AUDIO_URL,
                offset = KEPT_BYTES,
                openSink = { isAppended -> destination.also { opened += isAppended } },
                onBytes = { written, expected -> reports += written to expected },
            )

            // Then
            assertEquals(listOf(false), opened)
            assertContentEquals(audio, destination.readByteArray())
            assertEquals(audio.size.toLong() to audio.size.toLong(), reports.last())
            assertTrue(reports.all { (_, expected) -> expected == audio.size.toLong() }, reports.toString())
        }

    @Test
    fun `GIVEN kept bytes the server refuses to continue WHEN downloading THEN downloads the whole file again`() =
        runTest {
            // Given
            prepareScenario(
                respond = { request ->
                    if (request.headers[HttpHeaders.Range] != null) {
                        respond(
                            content = "",
                            status = HttpStatusCode.RequestedRangeNotSatisfiable,
                        )
                    } else {
                        respondAudio(contentLength = audio.size.toLong())
                    }
                },
            )
            val destination = Buffer()
            val opened = mutableListOf<Boolean>()

            // When
            dataSource.downloadResumableFile(
                url = AUDIO_URL,
                offset = KEPT_BYTES,
                openSink = { isAppended -> destination.also { opened += isAppended } },
                onBytes = { _, _ -> },
            )

            // Then
            assertEquals(
                listOf(
                    "bytes=$KEPT_BYTES-",
                    null,
                ),
                requestedRanges,
            )
            assertEquals(listOf(false), opened)
            assertContentEquals(audio, destination.readByteArray())
        }

    @Test
    fun `GIVEN a range that starts elsewhere WHEN downloading a resumable file THEN starts the file over`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.headers[HttpHeaders.Range] != null) {
                    respondPartialAudio(start = 0)
                } else {
                    respondAudio(contentLength = audio.size.toLong())
                }
            },
        )
        val destination = Buffer()
        val opened = mutableListOf<Boolean>()

        // When
        dataSource.downloadResumableFile(
            url = AUDIO_URL,
            offset = KEPT_BYTES,
            openSink = { isAppended -> destination.also { opened += isAppended } },
            onBytes = { _, _ -> },
        )

        // Then
        assertEquals(
            listOf(
                "bytes=$KEPT_BYTES-",
                null,
            ),
            requestedRanges,
        )
        assertEquals(listOf(false), opened)
        assertContentEquals(audio, destination.readByteArray())
    }

    @Test
    fun `GIVEN kept bytes that are the whole file WHEN the range is refused THEN keeps them without downloading`() =
        runTest {
            // Given
            prepareScenario(
                respond = {
                    respond(
                        content = "",
                        status = HttpStatusCode.RequestedRangeNotSatisfiable,
                        headers = headersOf(HttpHeaders.ContentRange, "bytes */$KEPT_BYTES"),
                    )
                },
            )
            val opened = mutableListOf<Boolean>()
            val reports = mutableListOf<Pair<Long, Long?>>()

            // When
            dataSource.downloadResumableFile(
                url = AUDIO_URL,
                offset = KEPT_BYTES,
                openSink = { isAppended -> Buffer().also { opened += isAppended } },
                onBytes = { written, expected -> reports += written to expected },
            )

            // Then
            assertEquals(listOf<String?>("bytes=$KEPT_BYTES-"), requestedRanges)
            assertEquals(listOf(true), opened)
            assertEquals(listOf<Pair<Long, Long?>>(KEPT_BYTES to KEPT_BYTES), reports)
        }

    @Test
    fun `GIVEN no kept bytes and a range refusal WHEN downloading a resumable file THEN fails with its status`() =
        runTest {
            // Given
            prepareScenario(
                respond = {
                    respond(
                        content = "",
                        status = HttpStatusCode.RequestedRangeNotSatisfiable,
                    )
                },
            )

            // When
            val result = runCatching {
                dataSource.downloadResumableFile(
                    url = AUDIO_URL,
                    offset = 0,
                    openSink = { Buffer() },
                    onBytes = { _, _ -> },
                )
            }

            // Then
            val error = assertIs<EpisodeDownloadException>(result.exceptionOrNull())
            assertEquals(416, error.statusCode)
            assertEquals(1, requestedRanges.size)
        }

    @Test
    fun `GIVEN the Worker answers an error WHEN downloading a resumable file THEN fails without opening the file`() =
        runTest {
            // Given
            prepareScenario(
                respond = {
                    respond(
                        content = "",
                        status = HttpStatusCode.InternalServerError,
                    )
                },
            )
            val opened = mutableListOf<Boolean>()

            // When
            val result = runCatching {
                dataSource.downloadResumableFile(
                    url = AUDIO_URL,
                    offset = KEPT_BYTES,
                    openSink = { isAppended -> Buffer().also { opened += isAppended } },
                    onBytes = { _, _ -> },
                )
            }

            // Then
            val error = assertIs<EpisodeDownloadException>(result.exceptionOrNull())
            assertEquals(500, error.statusCode)
            assertEquals(emptyList(), opened)
        }

    @Test
    fun `GIVEN a catalog naming the media origin WHEN fetching it THEN keeps that origin without its trailing slash`() =
        runTest {
            // Given
            prepareScenario(respond = { respondJson(catalogBody(mediaBaseUrl = "$MEDIA_ORIGIN/")) })

            // When
            dataSource.fetchCatalog()

            // Then
            assertEquals(MEDIA_ORIGIN, mediaOrigin.baseUrl)
        }

    @Test
    fun `GIVEN a known origin and a catalog naming another WHEN fetching it THEN keeps the newer origin`() = runTest {
        // Given
        prepareScenario(respond = { respondJson(catalogBody(mediaBaseUrl = OTHER_MEDIA_ORIGIN)) })
        mediaOrigin.update(MEDIA_ORIGIN)

        // When
        dataSource.fetchCatalog()

        // Then
        assertEquals(OTHER_MEDIA_ORIGIN, mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a known origin and a catalog from an older backend WHEN fetching it THEN keeps the known origin`() =
        runTest {
            // Given
            prepareScenario(respond = { respondJson(catalogBody(mediaBaseUrl = null)) })
            mediaOrigin.update(MEDIA_ORIGIN)

            // When
            dataSource.fetchCatalog()

            // Then
            assertEquals(MEDIA_ORIGIN, mediaOrigin.baseUrl)
        }

    @Test
    fun `GIVEN a catalog from an older backend WHEN fetching it first THEN the origin stays unknown`() = runTest {
        // Given
        prepareScenario(respond = { respondJson(catalogBody(mediaBaseUrl = null)) })

        // When
        dataSource.fetchCatalog()

        // Then
        assertNull(mediaOrigin.baseUrl)
    }

    @Test
    fun `GIVEN a series naming the media origin WHEN fetching it THEN keeps that origin without its trailing slash`() =
        runTest {
            // Given
            prepareScenario(respond = { respondJson(seriesBody(mediaBaseUrl = "$MEDIA_ORIGIN/")) })

            // When
            dataSource.fetchSeries("genesis")

            // Then
            assertEquals(MEDIA_ORIGIN, mediaOrigin.baseUrl)
        }

    @Test
    fun `GIVEN a known origin and a series from an older backend WHEN fetching it THEN keeps the known origin`() =
        runTest {
            // Given
            prepareScenario(respond = { respondJson(seriesBody(mediaBaseUrl = null)) })
            mediaOrigin.update(MEDIA_ORIGIN)

            // When
            dataSource.fetchSeries("genesis")

            // Then
            assertEquals(MEDIA_ORIGIN, mediaOrigin.baseUrl)
        }

    private fun catalogBody(mediaBaseUrl: String?): String =
        """{"catalog": [${readGenesisSeries()}]${mediaBaseUrlField(mediaBaseUrl)}}"""

    private fun seriesBody(mediaBaseUrl: String?): String =
        """{"series": ${readGenesisSeries()}${mediaBaseUrlField(mediaBaseUrl)}}"""

    private fun mediaBaseUrlField(mediaBaseUrl: String?): String =
        mediaBaseUrl?.let { url -> """, "media_base_url": "$url"""" }.orEmpty()

    private fun readGenesisSeries(): String =
        requireNotNull(javaClass.getResource("/fixtures/genesis-series.json")).readText()

    private fun MockRequestHandleScope.respondPartialAudio(start: Long = KEPT_BYTES): HttpResponseData {
        val rest = audio.copyOfRange(start.toInt(), audio.size)
        return respond(
            content = rest,
            status = HttpStatusCode.PartialContent,
            headers = headersOf(
                HttpHeaders.ContentLength to listOf(rest.size.toString()),
                HttpHeaders.ContentRange to listOf("bytes $start-${audio.size - 1}/${audio.size}"),
            ),
        )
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
        requestedRanges = mutableListOf()
        val recordedRanges = requestedRanges
        mediaOrigin = EpisodeMediaOrigin()
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Unconfined
                reuseHandlers = true
                addHandler { request ->
                    recorded += request.url.toString()
                    recordedRanges += request.headers[HttpHeaders.Range]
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
            json = createEpisodesJson(Json { ignoreUnknownKeys = true }),
            mediaOrigin = mediaOrigin,
        )
    }

    private companion object {
        const val KEPT_BYTES = 50L * 1024
        const val MEDIA_ORIGIN = "https://media.bibleplanner.app"
        const val OTHER_MEDIA_ORIGIN = "https://media2.bibleplanner.app"
        const val AUDIO_URL = "https://media.test/podcasts/genesis/01/v1/en/audio.m4a?grant=tok"
    }
}
