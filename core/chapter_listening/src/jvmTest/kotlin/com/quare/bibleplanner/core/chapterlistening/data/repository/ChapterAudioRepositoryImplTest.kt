package com.quare.bibleplanner.core.chapterlistening.data.repository

import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioCacheDataSourceImpl
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioRemoteDataSourceImpl
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ChapterAudioMapper
import com.quare.bibleplanner.core.chapterlistening.data.model.ChapterAudioCacheDirectory
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioFailureModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioResultModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioVerseModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioWordModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.FakeChapterListeningUnlockRepository
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDateTime
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class ChapterAudioRepositoryImplTest {
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisTwo = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val freeUnlock = ListeningUnlockModel(
        chapter = genesisOne,
        source = ListeningUnlockSource.FREE,
        isKnownByAccount = false,
    )
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var directory: Path
    private lateinit var repository: ChapterAudioRepositoryImpl
    private lateinit var unlockRepository: FakeChapterListeningUnlockRepository
    private lateinit var requests: MutableList<RecordedRequest>

    @BeforeTest
    fun setUp() {
        directory = Path(Files.createTempDirectory("chapter_audio").toString())
    }

    @AfterTest
    fun tearDown() {
        java.io.File(directory.toString()).deleteRecursively()
    }

    @Test
    fun `GIVEN a chapter not cached WHEN getting its audio THEN downloads it with the user token and caches it`() =
        runTest {
            // Given
            prepareScenario(respond = respondOk())

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            val audioPath = Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3").toString()
            assertEquals(
                ChapterAudioResultModel.Ready(
                    ChapterAudioModel(
                        audioPath = audioPath,
                        titleWords = listOf(
                            ChapterAudioWordModel(
                                offset = 0,
                                start = 0.1.seconds,
                                end = 0.5.seconds,
                            ),
                            ChapterAudioWordModel(
                                offset = 8,
                                start = 0.6.seconds,
                                end = 0.9.seconds,
                            ),
                        ),
                        verses = listOf(
                            ChapterAudioVerseModel(
                                number = 1,
                                headingStart = null,
                                headingWords = emptyList(),
                                start = 2.seconds,
                                end = 5.5.seconds,
                                words = listOf(
                                    ChapterAudioWordModel(
                                        offset = 0,
                                        start = 2.05.seconds,
                                        end = 2.175.seconds,
                                    ),
                                ),
                            ),
                            ChapterAudioVerseModel(
                                number = 2,
                                headingStart = 6.seconds,
                                headingWords = listOf(
                                    ChapterAudioWordModel(
                                        offset = 0,
                                        start = 6.05.seconds,
                                        end = 6.25.seconds,
                                    ),
                                ),
                                start = 7.seconds,
                                end = 10.seconds,
                                words = emptyList(),
                            ),
                        ),
                        duration = 14.seconds,
                    ),
                ),
                result,
            )
            assertEquals(AUDIO, java.io.File(audioPath).readText())
            assertEquals(
                """{"book":"GENESIS","chapter":1,"version":"A21","utc_offset_minutes":-180,"unlock":"free"}""",
                requests.first().body,
            )
            assertEquals(
                mapOf(
                    "/A21/cast-pt-1/1.0.0-1/GENESIS/1.json" to "Bearer access-token",
                    "/A21/cast-pt-1/1.0.0-1/GENESIS/1.mp3" to "Bearer access-token",
                ),
                findDownloadAuthorizations(),
            )
        }

    @Test
    fun `GIVEN an audio URL with a query WHEN getting the audio THEN names the file after its path only`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".json") || request.url.host == AUDIO_HOST) {
                    respondOk()(request)
                } else {
                    respondJson(FUNCTION_RESPONSE.replace("1.mp3", "1.mp3?v=1.2"))
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(
            Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3").toString(),
            (result as ChapterAudioResultModel.Ready).audio.audioPath,
        )
    }

    @Test
    fun `GIVEN an audio URL without an extension WHEN getting the audio THEN keeps the revision in the file name`() =
        runTest {
            // Given
            prepareScenario(
                respond = { request ->
                    if (request.url.encodedPath.endsWith(".json") || request.url.host == AUDIO_HOST) {
                        respondOk()(request)
                    } else {
                        respondJson(FUNCTION_RESPONSE.replace("GENESIS/1.mp3", "GENESIS/1"))
                    }
                },
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(
                Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3").toString(),
                (result as ChapterAudioResultModel.Ready).audio.audioPath,
            )
        }

    @Test
    fun `GIVEN a cached chapter WHEN getting its audio again THEN serves it without the network`() = runTest {
        // Given
        prepareScenario(respond = respondOk())
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )
        val requestCount = requests.size

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(requestCount, requests.size)
    }

    @Test
    fun `GIVEN a 401 from the function WHEN getting the audio THEN asks to sign in`() = runTest {
        // Given
        prepareScenario(
            respond = respondFunction(
                status = HttpStatusCode.Unauthorized,
                body = """{"error":"Unauthorized"}""",
            ),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NOT_SIGNED_IN), result)
    }

    @Test
    fun `GIVEN an expired access token WHEN getting the audio THEN renews it and downloads the chapter`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                val isRenewed = request.headers[HttpHeaders.Authorization] == "Bearer renewed-token"
                when {
                    request.url.encodedPath.endsWith("/token") -> respondJson(RENEWED_SESSION)

                    isRenewed || request.url.host == AUDIO_HOST -> respondOk()(request)

                    else -> respondFunction(
                        status = HttpStatusCode.Unauthorized,
                        body = """{"error":"Unauthorized"}""",
                    )(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(
            mapOf(
                "/A21/cast-pt-1/1.0.0-1/GENESIS/1.json" to "Bearer renewed-token",
                "/A21/cast-pt-1/1.0.0-1/GENESIS/1.mp3" to "Bearer renewed-token",
            ),
            findDownloadAuthorizations(),
        )
    }

    @Test
    fun `GIVEN an auth server error while renewing the session WHEN getting the audio THEN says it is unavailable`() =
        runTest {
            // Given
            prepareScenario(
                respond = { request ->
                    if (request.url.encodedPath.endsWith("/token")) {
                        respondFunction(
                            status = HttpStatusCode.InternalServerError,
                            body = """{"error":"down"}""",
                        )(request)
                    } else {
                        respondFunction(
                            status = HttpStatusCode.Unauthorized,
                            body = """{"error":"Unauthorized"}""",
                        )(request)
                    }
                },
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        }

    @Test
    fun `GIVEN an expiring session while offline WHEN getting the audio THEN asks for a connection`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            now = 4_000_000_000_000L,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN a manifest that leaves out the headings WHEN getting the audio THEN reads the verses`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".json")) {
                    respondJson(MANIFEST.replace(""""heading":null,""", ""))
                } else {
                    respondOk()(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        val audio = (result as ChapterAudioResultModel.Ready).audio
        assertEquals(null, audio.verses.first().headingStart)
    }

    @Test
    fun `GIVEN a malformed word WHEN getting the audio THEN skips only that word`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".json")) {
                    respondJson(MANIFEST.replace("[[0,50,125]]", "[[0,50.5,125],[4,null,10],\"bad\"]"))
                } else {
                    respondOk()(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        val audio = (result as ChapterAudioResultModel.Ready).audio
        assertEquals(
            listOf(
                ChapterAudioWordModel(
                    offset = 0,
                    start = 2050.5.milliseconds,
                    end = 2175.5.milliseconds,
                ),
            ),
            audio.verses.first().words,
        )
    }

    @Test
    fun `GIVEN a manifest without word timings WHEN getting the audio THEN reads the verses without words`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".json")) {
                    respondJson(MANIFEST.replace(Regex(""",?"words":\[(\[[0-9,]*\],?)*\]"""), ""))
                } else {
                    respondOk()(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        val audio = (result as ChapterAudioResultModel.Ready).audio
        assertEquals(listOf(emptyList(), emptyList()), audio.verses.map { it.words })
        assertEquals(emptyList(), audio.titleWords)
    }

    @Test
    fun `GIVEN a 403 from the function WHEN getting the audio THEN says the version has no narration`() = runTest {
        // Given
        prepareScenario(
            respond = respondFunction(
                status = HttpStatusCode.Forbidden,
                body = """{"error":"off","code":"VERSION_NOT_ENABLED"}""",
            ),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.VERSION_NOT_ENABLED), result)
    }

    @Test
    fun `GIVEN a 403 for another reason from the function WHEN getting the audio THEN says it is unavailable`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondFunction(
                    status = HttpStatusCode.Forbidden,
                    body = """{"error":"forbidden"}""",
                ),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        }

    @Test
    fun `GIVEN the monthly budget spent from the function WHEN getting the audio THEN says the budget is spent`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondFunction(
                    status = HttpStatusCode.ServiceUnavailable,
                    body = """{"error":"spent","code":"MONTHLY_BUDGET_REACHED"}""",
                ),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.BUDGET_REACHED), result)
        }

    @Test
    fun `GIVEN the free chapters used up from the function WHEN getting the audio THEN says the limit is reached`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondFunction(
                    status = HttpStatusCode.PaymentRequired,
                    body = """{"error":"limit","code":"LISTENING_LIMIT_REACHED"}""",
                ),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.LIMIT_REACHED), result)
        }

    @Test
    fun `GIVEN a generation in progress from the function WHEN getting the audio THEN says the audio is unavailable`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondFunction(
                    status = HttpStatusCode.ServiceUnavailable,
                    body = """{"error":"busy","code":"GENERATION_IN_PROGRESS"}""",
                ),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        }

    @Test
    fun `GIVEN a failed generation from the function WHEN getting the audio THEN says the audio is unavailable`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondFunction(
                    status = HttpStatusCode.BadGateway,
                    body = "not json",
                ),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        }

    @Test
    fun `GIVEN no connection WHEN getting an uncached chapter THEN asks for a connection`() = runTest {
        // Given
        prepareScenario(respond = { throw IOException("offline") })

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN no signed-in user WHEN downloading the audio THEN asks to sign in`() = runTest {
        // Given
        prepareScenario(
            respond = respondOk(),
            isSignedIn = false,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NOT_SIGNED_IN), result)
    }

    @Test
    fun `GIVEN the audio download fails WHEN getting the audio THEN caches nothing`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".mp3")) {
                    respond(
                        content = "",
                        status = HttpStatusCode.InternalServerError,
                    )
                } else {
                    respondOk()(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        assertFalse(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3")))
    }

    @Test
    fun `GIVEN an audio stream cut short WHEN getting the audio THEN caches nothing and asks for a connection`() =
        runTest {
            // Given
            prepareScenario(
                respond = { request ->
                    if (request.url.encodedPath.endsWith(".mp3")) {
                        respond(
                            content = AUDIO,
                            status = HttpStatusCode.OK,
                            headers = headersOf(
                                name = HttpHeaders.ContentLength,
                                value = "${AUDIO.length * 2}",
                            ),
                        )
                    } else {
                        respondOk()(request)
                    }
                },
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
            assertFalse(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3")))
        }

    @Test
    fun `GIVEN a decompressed body longer than its Content-Length WHEN getting the audio THEN plays it`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".mp3")) {
                    respond(
                        content = AUDIO,
                        status = HttpStatusCode.OK,
                        headers = headersOf(
                            name = HttpHeaders.ContentLength,
                            value = "${AUDIO.length / 2}",
                        ),
                    )
                } else {
                    respondOk()(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(
            Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3").toString(),
            (result as ChapterAudioResultModel.Ready).audio.audioPath,
        )
    }

    @Test
    fun `GIVEN a manifest that cannot be read WHEN getting the audio THEN caches nothing`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.encodedPath.endsWith(".json")) respondJson("{}") else respondOk()(request)
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        assertFalse(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3")))
        assertFalse(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3.part")))
    }

    @Test
    fun `GIVEN the worker refuses the token WHEN downloading THEN asks to sign in`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                when {
                    request.url.host == AUDIO_HOST -> respond(
                        content = "",
                        status = HttpStatusCode.Unauthorized,
                    )

                    request.url.encodedPath.endsWith("/token") -> respondJson(RENEWED_SESSION)

                    else -> respondOk()(request)
                }
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NOT_SIGNED_IN), result)
    }

    @Test
    fun `GIVEN a cached manifest that no longer reads WHEN getting the audio THEN downloads it again`() = runTest {
        // Given
        prepareScenario(respond = respondOk())
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )
        java.io.File(directory.toString(), "A21_cast-pt-1_1.0.0-1_GENESIS_1.json").writeText("{}")
        val requestCount = requests.size

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(requestCount + 3, requests.size)
    }

    @Test
    fun `GIVEN a generation that outlasts the timeout WHEN getting the audio THEN says it is unavailable`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                throw HttpRequestTimeoutException(
                    url = request.url.toString(),
                    timeoutMillis = 90_000L,
                )
            },
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
    }

    @Test
    fun `GIVEN a device that cannot store the audio WHEN getting it THEN says it is unavailable`() = runTest {
        // Given
        prepareScenario(respond = respondOk())
        java.io.File(directory.toString()).deleteRecursively()
        java.io.File(directory.toString()).writeText("not a directory")

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
    }

    @Test
    fun `GIVEN a cached chapter with a newer revision on the server WHEN refreshing THEN serves the new file`() =
        runTest {
            // Given
            prepareScenario(respond = respondOk())
            repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )
            prepareScenario(respond = respondOk(revision = "1.0.0-2"))

            // When
            repository.refresh(
                bibleVersionId = "A21",
                chapter = genesisOne,
            )

            // Then
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )
            assertEquals(
                Path(directory, "A21_cast-pt-1_1.0.0-2_GENESIS_1.mp3").toString(),
                (result as ChapterAudioResultModel.Ready).audio.audioPath,
            )
        }

    @Test
    fun `GIVEN a cached chapter WHEN refreshing it twice THEN asks the server once`() = runTest {
        // Given
        prepareScenario(respond = respondOk())
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )
        prepareScenario(respond = respondOk())

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertEquals(1, requests.size)
        assertTrue(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3")))
    }

    @Test
    fun `GIVEN a check that failed offline WHEN refreshing again THEN asks the server again`() = runTest {
        // Given
        prepareScenario(respond = respondOk())
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )
        prepareScenario(respond = { throw IOException("offline") })
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )
        prepareScenario(respond = respondOk(revision = "1.0.0-2"))

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertTrue(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-2_GENESIS_1.mp3")))
    }

    @Test
    fun `GIVEN a cached chapter WHEN evicting it THEN downloads it again next time`() = runTest {
        // Given
        prepareScenario(respond = respondOk())
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )
        val requestCount = requests.size

        // When
        repository.evict(Path(directory, "A21_cast-pt-1_1.0.0-1_GENESIS_1.mp3").toString())
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(requestCount * 2, requests.size)
    }

    @Test
    fun `GIVEN a chapter unlocked with a video WHEN playing it THEN tells the server it was a rewarded unlock`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondOk(),
                unlocks = listOf(freeUnlock.copy(source = ListeningUnlockSource.REWARDED)),
            )

            // When
            repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(listOf("rewarded"), findRequestedUnlocks())
        }

    @Test
    fun `GIVEN a chapter unlocked with a video WHEN prefetching it THEN tells the server it was a rewarded unlock`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondOk(),
                unlocks = listOf(freeUnlock.copy(source = ListeningUnlockSource.REWARDED)),
            )

            // When
            repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = false,
            )

            // Then
            assertEquals(listOf("rewarded"), findRequestedUnlocks())
        }

    @Test
    fun `GIVEN only another chapter unlocked WHEN prefetching this one THEN asks without spending an unlock`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondOk(),
                unlocks = listOf(freeUnlock.copy(chapter = genesisTwo)),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = false,
            )

            // Then
            assertTrue(result is ChapterAudioResultModel.Ready)
            assertEquals(listOf<String?>(null), findRequestedUnlocks())
            assertEquals(listOf(-180), findRequestedOffsets())
        }

    @Test
    fun `GIVEN a cached chapter unlocked with a video WHEN refreshing it THEN tells the server how`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock.copy(source = ListeningUnlockSource.REWARDED)),
        )

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertEquals(listOf("rewarded"), findRequestedUnlocks())
        assertEquals(listOf(-180), findRequestedOffsets())
    }

    @Test
    fun `GIVEN a cached chapter with no unlock WHEN refreshing it THEN asks without spending an unlock`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondOk(),
            unlocks = emptyList(),
        )

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertEquals(listOf<String?>(null), findRequestedUnlocks())
    }

    @Test
    fun `GIVEN an unlock the account does not know WHEN its audio downloads THEN the account knows it`() = runTest {
        // Given
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an unlock the account does not know WHEN refreshing its audio THEN the account knows it`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock),
        )

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an unlock the server refuses WHEN refreshing its audio THEN drops the unlock`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondLimitReached(),
            unlocks = listOf(freeUnlock),
        )

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an unlock the server refuses WHEN playing an uncached chapter THEN drops only that unlock`() = runTest {
        // Given
        prepareScenario(
            respond = respondLimitReached(),
            unlocks = listOf(freeUnlock, freeUnlock.copy(chapter = genesisTwo)),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.LIMIT_REACHED), result)
        assertEquals(listOf(freeUnlock.copy(chapter = genesisTwo)), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN no connection WHEN playing an uncached chapter unlocked here THEN gives the unlock back`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN the monthly budget spent WHEN playing a chapter unlocked here THEN gives only its unlock back`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondBudgetReached(),
                unlocks = listOf(freeUnlock, freeUnlock.copy(chapter = genesisTwo)),
            )

            // When
            val result = playGenesisOne()

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.BUDGET_REACHED), result)
            assertEquals(listOf(freeUnlock.copy(chapter = genesisTwo)), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN a failed generation WHEN playing a chapter unlocked here THEN gives the unlock back`() = runTest {
        // Given
        prepareScenario(
            respond = respondFunction(
                status = HttpStatusCode.BadGateway,
                body = """{"error":"failed","code":"GENERATION_FAILED"}""",
            ),
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = playGenesisOne()

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.UNAVAILABLE), result)
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN a chapter the server narrated WHEN its download fails THEN stays spent as on the account`() = runTest {
        // Given
        prepareScenario(
            respond = { request ->
                if (request.url.host == AUDIO_HOST) throw IOException("offline")
                respondOk()(request)
            },
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = playGenesisOne()

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
        assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN a chapter still being prepared WHEN the person stops it THEN gives the unlock back`() = runTest {
        // Given
        prepareScenario(
            respond = { awaitCancellation() },
            unlocks = listOf(freeUnlock),
        )
        val playing = launch { playGenesisOne() }
        while (requests.isEmpty()) yield()

        // When
        playing.cancelAndJoin()

        // Then
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN cached audio waiting for the server WHEN the person stops it THEN gives the unlock back`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = { awaitCancellation() },
            unlocks = listOf(freeUnlock),
        )
        val playing = launch { playGenesisOne() }
        while (requests.isEmpty()) yield()

        // When
        playing.cancelAndJoin()

        // Then
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN cached audio stopped before it played WHEN playing it again THEN tells the account`() = runTest {
        // Given
        var isServerSilent = true
        cacheGenesisOne()
        prepareScenario(
            respond = { request ->
                if (isServerSilent) awaitCancellation()
                respondOk()(request)
            },
            unlocks = listOf(freeUnlock),
        )
        val stopped = launch { playGenesisOne() }
        while (requests.isEmpty()) yield()
        stopped.cancelAndJoin()
        isServerSilent = false
        requests.clear()

        // When
        val result = playGenesisOne()

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(listOf("free"), findRequestedUnlocks())
        assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an unlock given back WHEN a retry plays the chapter THEN it is spent on the account`() = runTest {
        // Given
        var isOffline = true
        prepareScenario(
            respond = { request ->
                if (isOffline) throw IOException("offline")
                respondOk()(request)
            },
            unlocks = listOf(freeUnlock),
        )
        playGenesisOne()
        isOffline = false

        // When
        val result = playGenesisOne()

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an unlock given back WHEN only the download of a retry fails THEN it is spent on the account`() =
        runTest {
            // Given
            var isOffline = true
            prepareScenario(
                respond = { request ->
                    if (isOffline || request.url.host == AUDIO_HOST) throw IOException("offline")
                    respondOk()(request)
                },
                unlocks = listOf(freeUnlock),
            )
            playGenesisOne()
            isOffline = false

            // When
            val result = playGenesisOne()

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
            assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN no unlock to give back WHEN a retry plays the chapter THEN records no unlock`() = runTest {
        // Given
        var isOffline = true
        prepareScenario(
            respond = { request ->
                if (isOffline) throw IOException("offline")
                respondOk()(request)
            },
        )
        playGenesisOne()
        isOffline = false

        // When
        val result = playGenesisOne()

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN a chapter that already played offline WHEN another version has no audio THEN it stays spent`() =
        runTest {
            // Given
            cacheGenesisOne()
            prepareScenario(
                respond = { throw IOException("offline") },
                unlocks = listOf(freeUnlock),
            )
            playGenesisOne()
            repository.markPlayed(genesisOne)

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "WEB",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NO_CONNECTION), result)
            assertEquals(listOf(freeUnlock), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN an unlock the account knows WHEN its audio does not come THEN it stays spent`() = runTest {
        // Given
        val knownUnlock = freeUnlock.copy(isKnownByAccount = true)
        prepareScenario(
            respond = respondBudgetReached(),
            unlocks = listOf(knownUnlock),
        )

        // When
        playGenesisOne()

        // Then
        assertEquals(listOf(knownUnlock), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN a chapter unlocked with a video WHEN no audio comes THEN keeps it unlocked for another try`() = runTest {
        // Given
        val rewardedUnlock = freeUnlock.copy(source = ListeningUnlockSource.REWARDED)
        prepareScenario(
            respond = respondBudgetReached(),
            unlocks = listOf(rewardedUnlock),
        )

        // When
        playGenesisOne()

        // Then
        assertEquals(listOf(rewardedUnlock), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an expired session WHEN playing a chapter unlocked here THEN keeps it for the next sign-in`() = runTest {
        // Given
        prepareScenario(
            respond = respondFunction(
                status = HttpStatusCode.Unauthorized,
                body = """{"error":"Unauthorized"}""",
            ),
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = playGenesisOne()

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.NOT_SIGNED_IN), result)
        assertEquals(listOf(freeUnlock), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN an unlocked chapter WHEN its prefetch fails THEN keeps the unlock`() = runTest {
        // Given
        prepareScenario(
            respond = respondBudgetReached(),
            unlocks = listOf(freeUnlock),
        )

        // When
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = false,
        )

        // Then
        assertEquals(listOf(freeUnlock), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN cached audio with an untold unlock WHEN the server accepts it THEN plays and the account knows it`() =
        runTest {
            // Given
            cacheGenesisOne()
            prepareScenario(
                respond = respondOk(),
                unlocks = listOf(freeUnlock),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertTrue(result is ChapterAudioResultModel.Ready)
            assertEquals(listOf("free"), findRequestedUnlocks())
            assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN current cached audio the play told the server about WHEN refreshing THEN asks nothing more`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock),
        )
        repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // When
        repository.refresh(
            bibleVersionId = "A21",
            chapter = genesisOne,
        )

        // Then
        assertEquals(1, requests.size)
    }

    @Test
    fun `GIVEN outdated cached audio the play told the server about WHEN refreshing THEN serves the new file`() =
        runTest {
            // Given
            cacheGenesisOne()
            prepareScenario(
                respond = respondOk(revision = "1.0.0-2"),
                unlocks = listOf(freeUnlock),
            )
            repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // When
            repository.refresh(
                bibleVersionId = "A21",
                chapter = genesisOne,
            )

            // Then
            assertTrue(SystemFileSystem.exists(Path(directory, "A21_cast-pt-1_1.0.0-2_GENESIS_1.mp3")))
        }

    @Test
    fun `GIVEN cached audio with an untold unlock WHEN the server refuses it THEN the limit is reached`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondLimitReached(),
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.LIMIT_REACHED), result)
        assertEquals(emptyList(), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN cached audio with an untold unlock WHEN playing it offline THEN plays and keeps the unlock untold`() =
        runTest {
            // Given
            cacheGenesisOne()
            prepareScenario(
                respond = { throw IOException("offline") },
                unlocks = listOf(freeUnlock),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertTrue(result is ChapterAudioResultModel.Ready)
            assertEquals(listOf(freeUnlock), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN cached audio with an untold unlock WHEN the server fails THEN plays and keeps the unlock untold`() =
        runTest {
            // Given
            cacheGenesisOne()
            prepareScenario(
                respond = respondFunction(
                    status = HttpStatusCode.InternalServerError,
                    body = """{"error":"down"}""",
                ),
                unlocks = listOf(freeUnlock),
            )

            // When
            val result = repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertTrue(result is ChapterAudioResultModel.Ready)
            assertEquals(listOf(freeUnlock), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN cached audio with an untold unlock WHEN the server is silent THEN plays after five seconds`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = { awaitCancellation() },
            unlocks = listOf(freeUnlock),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(5.seconds, testScheduler.currentTime.milliseconds)
        assertEquals(listOf(freeUnlock), unlockRepository.unlocks)
    }

    @Test
    fun `GIVEN cached audio played offline with an untold unlock WHEN playing it online THEN tells the account`() =
        runTest {
            // Given
            var isOffline = true
            cacheGenesisOne()
            prepareScenario(
                respond = { request ->
                    if (isOffline) throw IOException("offline")
                    respondOk()(request)
                },
                unlocks = listOf(freeUnlock),
            )
            repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )
            isOffline = false
            requests.clear()

            // When
            repository.loadChapterAudio(
                bibleVersionId = "A21",
                chapter = genesisOne,
                isForPlayback = true,
            )

            // Then
            assertEquals(listOf("free"), findRequestedUnlocks())
            assertEquals(listOf(freeUnlock.copy(isKnownByAccount = true)), unlockRepository.unlocks)
        }

    @Test
    fun `GIVEN cached audio with an unlock the account knows WHEN playing it THEN asks the server nothing`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = { throw IOException("offline") },
            unlocks = listOf(freeUnlock.copy(isKnownByAccount = true)),
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `GIVEN an unlock record that cannot be read WHEN playing an uncached chapter THEN plays it`() = runTest {
        // Given
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock),
            isStorageFailing = true,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
        assertEquals(listOf("free"), findRequestedUnlocks())
    }

    @Test
    fun `GIVEN an unlock record that cannot be read WHEN playing cached audio THEN plays it`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = { throw IOException("offline") },
            unlocks = listOf(freeUnlock),
            isStorageFailing = true,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
    }

    @Test
    fun `GIVEN an unlock record that cannot be written WHEN playing an uncached chapter THEN plays it`() = runTest {
        // Given
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock),
            isWriteFailing = true,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
    }

    @Test
    fun `GIVEN an unlock record that cannot be written WHEN the server accepts cached audio THEN plays it`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondOk(),
            unlocks = listOf(freeUnlock),
            isWriteFailing = true,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertTrue(result is ChapterAudioResultModel.Ready)
    }

    @Test
    fun `GIVEN an unlock record that cannot be written WHEN the server refuses THEN the limit is reached`() = runTest {
        // Given
        cacheGenesisOne()
        prepareScenario(
            respond = respondLimitReached(),
            unlocks = listOf(freeUnlock),
            isWriteFailing = true,
        )

        // When
        val result = repository.loadChapterAudio(
            bibleVersionId = "A21",
            chapter = genesisOne,
            isForPlayback = true,
        )

        // Then
        assertEquals(ChapterAudioResultModel.Failed(ChapterAudioFailureModel.LIMIT_REACHED), result)
    }

    private suspend fun TestScope.cacheGenesisOne() {
        prepareScenario(respond = respondOk())
        playGenesisOne()
    }

    private suspend fun playGenesisOne(): ChapterAudioResultModel = repository.loadChapterAudio(
        bibleVersionId = "A21",
        chapter = genesisOne,
        isForPlayback = true,
    )

    private fun findRequestedUnlocks(): List<String?> = findFunctionBodies().map { body ->
        body["unlock"]?.jsonPrimitive?.contentOrNull
    }

    private fun findRequestedOffsets(): List<Int?> = findFunctionBodies().map { body ->
        body["utc_offset_minutes"]?.jsonPrimitive?.int
    }

    private fun findFunctionBodies(): List<JsonObject> = requests
        .filter { it.path.endsWith("/get-chapter-audio") }
        .map { request -> json.parseToJsonElement(request.body).jsonObject }

    private fun respondLimitReached(): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData =
        respondFunction(
            status = HttpStatusCode.PaymentRequired,
            body = """{"error":"limit","code":"LISTENING_LIMIT_REACHED"}""",
        )

    private fun respondBudgetReached(): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData =
        respondFunction(
            status = HttpStatusCode.ServiceUnavailable,
            body = """{"error":"spent","code":"MONTHLY_BUDGET_REACHED"}""",
        )

    private fun respondOk(
        revision: String = "1.0.0-1",
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { request ->
        when {
            request.url.encodedPath.endsWith(".json") -> respondJson(MANIFEST)

            request.url.encodedPath.endsWith(".mp3") -> respond(
                content = AUDIO,
                status = HttpStatusCode.OK,
            )

            else -> respondJson(FUNCTION_RESPONSE.replace("1.0.0-1", revision))
        }
    }

    private fun respondFunction(
        status: HttpStatusCode,
        body: String,
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = {
        respond(
            content = body,
            status = status,
            headers = headersOf(
                name = HttpHeaders.ContentType,
                value = "application/json",
            ),
        )
    }

    private fun MockRequestHandleScope.respondJson(body: String): HttpResponseData = respond(
        content = body,
        status = HttpStatusCode.OK,
        headers = headersOf(
            name = HttpHeaders.ContentType,
            value = "application/json",
        ),
    )

    private fun findDownloadAuthorizations(): Map<String, String?> = requests
        .filter { it.host == AUDIO_HOST }
        .associate { it.path to it.authorization }

    private class RecordedRequest(
        val host: String,
        val path: String,
        val authorization: String?,
        val body: String,
    )

    private suspend fun TestScope.prepareScenario(
        respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
        isSignedIn: Boolean = true,
        now: Long = 0L,
        unlocks: List<ListeningUnlockModel> = emptyList(),
        isStorageFailing: Boolean = false,
        isWriteFailing: Boolean = false,
    ) {
        unlockRepository = FakeChapterListeningUnlockRepository(accountStatus = null)
        unlockRepository.unlocks = unlocks
        unlockRepository.isStorageFailing = isStorageFailing
        unlockRepository.isWriteFailing = isWriteFailing
        requests = mutableListOf()
        val recorded = requests
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Unconfined
                reuseHandlers = true
                addHandler { request ->
                    recorded += RecordedRequest(
                        host = request.url.host,
                        path = request.url.encodedPath,
                        authorization = request.headers[HttpHeaders.Authorization],
                        body = request.body.toByteArray().decodeToString(),
                    )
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
        // Auth loads its (empty) stored session in the background, which would clear an imported one.
        client.auth.awaitInitialization()
        if (isSignedIn) {
            client.auth.importSession(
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
        }
        repository = ChapterAudioRepositoryImpl(
            remoteDataSource = ChapterAudioRemoteDataSourceImpl(
                functions = client.functions,
                httpClient = HttpClient(engine) { install(HttpTimeout) },
                auth = client.auth,
                json = json,
                freshSessionRunner = FreshSessionRunner(
                    auth = client.auth,
                    checkRemoteSessionState = {
                        suspendRunCatching { client.auth.refreshCurrentSession() }.fold(
                            onSuccess = { RemoteSessionState.ACTIVE },
                            onFailure = { throwable ->
                                if (throwable is RestException && throwable.statusCode in 400..499) {
                                    RemoteSessionState.REVOKED
                                } else {
                                    RemoteSessionState.UNKNOWN
                                }
                            },
                        )
                    },
                    currentTimestampProvider = { now },
                ),
            ),
            cacheDataSource = ChapterAudioCacheDataSourceImpl(
                directory = ChapterAudioCacheDirectory(directory),
                maxBytes = MAX_CACHE_BYTES,
                json = json,
                currentTimestampProvider = { 0L },
                dispatcher = StandardTestDispatcher(testScheduler),
            ),
            bookIdWireNameMapper = BookIdWireNameMapper(),
            chapterAudioMapper = ChapterAudioMapper(json),
            unlockRepository = unlockRepository,
            dateProvider = ListeningDateProvider(
                currentTimestampProvider = { 0L },
                localDateTimeProvider = { LocalDateTime.parse("1969-12-31T21:00") },
            ),
            json = json,
        )
    }

    private companion object {
        const val AUDIO_HOST = "audio.test"
        const val AUDIO = "ID3 fake chapter audio"
        const val MAX_CACHE_BYTES = 10L * 1024 * 1024
        const val FUNCTION_RESPONSE =
            """{"audio_url":"https://audio.test/A21/cast-pt-1/1.0.0-1/GENESIS/1.mp3",""" +
                """"manifest_url":"https://audio.test/A21/cast-pt-1/1.0.0-1/GENESIS/1.json",""" +
                """"duration_ms":14000,"cast":"pt-1"}"""
        const val RENEWED_SESSION =
            """{"access_token":"renewed-token","refresh_token":"renewed-refresh","expires_in":3600,""" +
                """"token_type":"bearer","user":{"id":"user-1","aud":"authenticated"}}"""
        const val MANIFEST =
            """{"cast":"pt-1","audio_version":1,"duration_ms":14000,""" +
                """"title":{"start_ms":0,"duration_ms":1500,"words":[[0,100,400],[8,600,300]]},""" +
                """"superscription":null,"verses":[""" +
                """{"number":1,"start_ms":2000,"duration_ms":3500,"heading":null,"parts":[],"words":[[0,50,125]]},""" +
                """{"number":2,"start_ms":7000,"duration_ms":3000,""" +
                """"heading":{"start_ms":6000,"duration_ms":800,"words":[[0,50,200]]},"parts":[],"words":[]}]}"""
    }
}
