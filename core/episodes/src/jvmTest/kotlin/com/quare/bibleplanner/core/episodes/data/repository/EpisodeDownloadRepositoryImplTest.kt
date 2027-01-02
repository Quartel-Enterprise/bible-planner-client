package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeDownloadFileStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeDownloadFileStoreImpl
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeFilesDownloader
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeMediaOrigin
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodePendingDownloadStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeSeriesFetcher
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSourceImpl
import com.quare.bibleplanner.core.episodes.data.dto.EpisodePendingDownloadDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeStorageException
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeMediaBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.data.mapper.TimelineMapper
import com.quare.bibleplanner.core.episodes.data.mapper.createEpisodesJson
import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.entity.EpisodeDownloadEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeEpisodeDownloadDao
import com.quare.bibleplanner.core.provider.supabase.testing.respondJson
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.utils.locale.Language
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.auth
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
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.Sink
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URI
import java.nio.file.Files
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeDownloadRepositoryImplTest {
    private val json = createEpisodesJson(Json { ignoreUnknownKeys = true })
    private val tempDirectory: File = Files.createTempDirectory("episode-downloads").toFile()

    // Why: macOS keeps app files under "Application Support", so the file URLs must survive a space.
    private val root = File(tempDirectory, "Application Support/episodes")
    private val audio = ByteArray(200 * 1024) { index -> (index % 251).toByte() }
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.PORTUGUESE_BRAZIL,
    )
    private lateinit var repository: EpisodeDownloadRepositoryImpl
    private lateinit var fileStore: EpisodeDownloadFileStore
    private lateinit var dao: FakeEpisodeDownloadDao
    private lateinit var pendingStore: EpisodePendingDownloadStore
    private lateinit var requests: MutableList<RecordedRequest>

    @AfterTest
    fun tearDown() {
        tempDirectory.deleteRecursively()
    }

    @Test
    fun `GIVEN a Pro user WHEN downloading an episode THEN asks for its grant and fetches every file with it`() =
        runTest {
            // Given
            prepareScenario()

            // When
            repository.download(key) {}

            // Then
            assertEquals(
                """{"action":"episode","book":"genesis","episode":1,"language":"pt-BR"}""",
                functionRequests().first().body,
            )
            assertTrue(workerRequests().isNotEmpty())
            assertTrue(
                workerRequests().all { request -> request.url.endsWith("?grant=tok") },
                workerRequests().toString(),
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN downloading an episode THEN keeps its files under the versioned folder of the grant`() =
        runTest {
            // Given
            prepareScenario()

            // When
            repository.download(key) {}

            // Then
            assertEquals(
                listOf(
                    "podcasts/genesis/01/v1/images/burning bush.webp",
                    "podcasts/genesis/01/v1/images/egypt.webp",
                    "podcasts/genesis/01/v1/images/lamp.webp",
                    "podcasts/genesis/01/v1/images/origins.webp",
                    "podcasts/genesis/01/v1/images/path.webp",
                    "podcasts/genesis/01/v1/images/tents.webp",
                    "podcasts/genesis/01/v1/pt-BR/audio.m4a",
                    "podcasts/genesis/01/v1/pt-BR/captions.vtt",
                    "podcasts/genesis/01/v1/pt-BR/thumb.jpg",
                    "podcasts/genesis/01/v1/pt-BR/timeline.json",
                    "series/genesis.json",
                ),
                storedFiles(),
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN downloading an episode THEN stores the audio as served`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.download(key) {}

        // Then
        assertTrue(audio.contentEquals(File(root, "podcasts/genesis/01/v1/pt-BR/audio.m4a").readBytes()))
    }

    @Test
    fun `GIVEN a picture name with a space WHEN downloading THEN requests it encoded and stores it decoded`() =
        runTest {
            // Given
            prepareScenario()

            // When
            repository.download(key) {}

            // Then
            assertTrue(
                workerRequests().any { request -> request.path == "$BASE_PATH/images/burning%20bush.webp" },
                workerRequests().toString(),
            )
            assertTrue(File(root, "podcasts/genesis/01/v1/images/burning bush.webp").exists())
        }

    @Test
    fun `GIVEN scenes repeating a picture WHEN downloading THEN requests the picture once`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.download(key) {}

        // Then
        assertEquals(1, workerRequests().count { request -> request.path == "$BASE_PATH/images/lamp.webp" })
    }

    @Test
    fun `GIVEN pictures downloaded with another language WHEN downloading THEN does not request them again`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(englishRow()))
            writeImagesOnDisk()

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertTrue(
                workerRequests().none { request -> request.path.startsWith("$BASE_PATH/images/") },
                workerRequests().toString(),
            )
            assertTrue(workerRequests().any { request -> request.path == "$BASE_PATH/pt-BR/audio.m4a" })
        }

    @Test
    fun `GIVEN pictures downloaded with another language WHEN downloading THEN leaves them out of its size`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(englishRow()))
            writeImagesOnDisk()

            // When
            val result = repository.download(key) {}

            // Then
            val languageSize = fileStore.sizeOf("$BASE_PATH_ON_DISK/pt-BR")
            assertEquals(languageSize, assertIs<EpisodeDownloadResultModel.Success>(result).download.sizeBytes)
        }

    @Test
    fun `GIVEN a file the timeline places outside the folder of the grant WHEN downloading THEN skips it`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                timeline = testTimeline(
                    media = """{"subtitles": "captions.vtt", "thumbnail": "../../shared/thumb.jpg"}""",
                ),
            ),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertIs<EpisodeDownloadResultModel.Success>(result)
        assertTrue(
            workerRequests().none { request -> request.path.endsWith("thumb.jpg") },
            workerRequests().toString(),
        )
        assertFalse(File(root, "podcasts/genesis/01/shared").exists())
    }

    @Test
    fun `GIVEN a Pro user WHEN downloading an episode THEN saves a row with its version folder size and time`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val result = repository.download(key) {}

            // Then
            val versionSize = fileStore.sizeOf("podcasts/genesis/01/v1")
            val expectedRow = EpisodeDownloadEntity(
                book = "genesis",
                episode = 1,
                language = "pt-BR",
                version = 1,
                basePath = "podcasts/genesis/01/v1",
                sizeBytes = versionSize,
                downloadedAtEpochMillis = NOW,
            )
            assertEquals(listOf(expectedRow), dao.rows.value)
            assertEquals(
                EpisodeDownloadResultModel.Success(
                    EpisodeDownloadModel(
                        key = key,
                        version = 1,
                        sizeBytes = versionSize,
                        downloadedAtEpochMillis = NOW,
                    ),
                ),
                result,
            )
            assertTrue(versionSize > audio.size, versionSize.toString())
        }

    @Test
    fun `GIVEN a downloaded episode WHEN opening its series offline THEN finds the copy saved with the download`() =
        runTest {
            // Given
            prepareScenario()
            repository.download(key) {}

            // When
            val series = repository.findSeriesOrNull("genesis")

            // Then
            assertEquals("genesis", assertNotNull(series).book)
            assertEquals(16, series.episodeCount)
        }

    @Test
    fun `GIVEN an episode with a drawing WHEN downloading it THEN keeps it in the place of the painted thumbnail`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertEquals(DRAWING_PATH, thumbnailOnDisk("pt-BR").readText())
            assertFalse(File(root, "podcasts/genesis/01/v3").exists())
        }

    @Test
    fun `GIVEN an episode with a drawing WHEN downloading it THEN asks for the drawing once with no grant`() = runTest {
        // Given
        prepareScenario(respond = respondDrawnEpisodes())

        // When
        repository.download(key) {}

        // Then
        assertEquals(
            listOf("https://$MEDIA_HOST$DRAWING_PATH"),
            workerRequests().filter { request -> request.path == DRAWING_PATH }.map(RecordedRequest::url),
        )
    }

    @Test
    fun `GIVEN an episode with a drawing WHEN downloading it THEN asks for no painted thumbnail`() = runTest {
        // Given
        prepareScenario(respond = respondDrawnEpisodes())

        // When
        repository.download(key) {}

        // Then
        assertEquals(emptyList(), paintedThumbnailRequests().map(RecordedRequest::url))
    }

    @Test
    fun `GIVEN an episode with a drawing WHEN downloading it THEN counts the drawing in its size`() = runTest {
        // Given
        prepareScenario(respond = respondDrawnEpisodes())

        // When
        val result = repository.download(key) {}

        // Then
        val versionSize = fileStore.sizeOf(BASE_PATH_ON_DISK)
        assertEquals(versionSize, assertIs<EpisodeDownloadResultModel.Success>(result).download.sizeBytes)
        assertEquals(listOf(versionSize), dao.rows.value.map(EpisodeDownloadEntity::sizeBytes))
    }

    @Test
    fun `GIVEN a downloaded episode with a drawing WHEN finding its media THEN shows the drawing from the device`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.download(key) {}
            val requestsBefore = requests.size

            // When
            val media = repository.findMediaOrNull(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                fetchPublishedVersion = { null },
            )

            // Then
            assertEquals(DRAWING_PATH, File(URI(assertNotNull(media?.thumbnail).url)).readText())
            assertEquals(requestsBefore, requests.size)
        }

    @Test
    fun `GIVEN a downloaded episode with a drawing WHEN opening its series offline THEN the copy names the drawing`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.download(key) {}

            // When
            val series = repository.findSeriesOrNull("genesis")

            // Then
            assertEquals(
                listOf(
                    null,
                    "01/v3/cover.webp",
                ),
                assertNotNull(series).episodes.map(SeriesEpisodeDto::thumbnail),
            )
        }

    @Test
    fun `GIVEN an episode downloaded with its drawing WHEN downloading another language THEN it gets its own copy`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.download(key) {}

            // When
            val result = repository.download(key.copy(language = Language.ENGLISH)) {}

            // Then
            assertEquals(DRAWING_PATH, thumbnailOnDisk("pt-BR").readText())
            assertEquals(DRAWING_PATH, thumbnailOnDisk("en").readText())
            assertEquals(
                fileStore.sizeOf("$BASE_PATH_ON_DISK/en"),
                assertIs<EpisodeDownloadResultModel.Success>(result).download.sizeBytes,
            )
        }

    @Test
    fun `GIVEN a plan older than the drawings WHEN downloading THEN keeps the thumbnail the timeline names`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(series = withMediaBaseUrl(readFixture("genesis-series.json"))),
            )

            // When
            repository.download(key) {}

            // Then
            assertEquals("$BASE_PATH/pt-BR/thumb.jpg", thumbnailOnDisk("pt-BR").readText())
            assertEquals(
                listOf("$BASE_PATH/pt-BR/thumb.jpg"),
                paintedThumbnailRequests().map(RecordedRequest::path),
            )
        }

    @Test
    fun `GIVEN a drawing and no known origin WHEN downloading THEN keeps the thumbnail the timeline names`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes(series = """{"series": ${drawnSeries()}}"""))

        // When
        val result = repository.download(key) {}

        // Then
        assertIs<EpisodeDownloadResultModel.Success>(result)
        assertEquals("$BASE_PATH/pt-BR/thumb.jpg", thumbnailOnDisk("pt-BR").readText())
    }

    @Test
    fun `GIVEN a language missing from the listed episode WHEN downloading THEN keeps the drawing`() = runTest {
        // Given
        prepareScenario(respond = respondDrawnEpisodes())

        // When
        val result = repository.download(key.copy(language = Language.SPANISH)) {}

        // Then
        assertIs<EpisodeDownloadResultModel.Success>(result)
        assertEquals(DRAWING_PATH, thumbnailOnDisk("es").readText())
    }

    @Test
    fun `GIVEN a drawing the Worker lacks WHEN downloading THEN succeeds with the painted thumbnail`() = runTest {
        // Given
        prepareScenario(
            respond = respondDrawnEpisodes(
                drawing = {
                    respond(
                        content = "",
                        status = HttpStatusCode.NotFound,
                    )
                },
            ),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals("$BASE_PATH/pt-BR/thumb.jpg", thumbnailOnDisk("pt-BR").readText())
        assertEquals(
            fileStore.sizeOf(BASE_PATH_ON_DISK),
            assertIs<EpisodeDownloadResultModel.Success>(result).download.sizeBytes,
        )
    }

    @Test
    fun `GIVEN a server error on the drawing WHEN downloading THEN succeeds with the painted thumbnail`() = runTest {
        // Given
        prepareScenario(
            respond = respondDrawnEpisodes(
                drawing = {
                    respond(
                        content = "",
                        status = HttpStatusCode.InternalServerError,
                    )
                },
            ),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertIs<EpisodeDownloadResultModel.Success>(result)
        assertEquals("$BASE_PATH/pt-BR/thumb.jpg", thumbnailOnDisk("pt-BR").readText())
    }

    @Test
    fun `GIVEN a drawing cut short WHEN downloading THEN keeps the painted thumbnail and no piece of the drawing`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondDrawnEpisodes(
                    drawing = {
                        respond(
                            content = DRAWING_PATH,
                            headers = headersOf(HttpHeaders.ContentLength, "1000"),
                        )
                    },
                ),
            )

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertEquals("$BASE_PATH/pt-BR/thumb.jpg", thumbnailOnDisk("pt-BR").readText())
            assertEquals(
                listOf(
                    "audio.m4a",
                    "captions.vtt",
                    "thumb.jpg",
                    "timeline.json",
                ),
                languageFiles("pt-BR"),
            )
        }

    @Test
    fun `GIVEN a drawing and a timeline without a thumbnail WHEN downloading THEN succeeds with none`() = runTest {
        // Given
        prepareScenario(
            respond = respondDrawnEpisodes(timeline = testTimeline(media = """{"subtitles": "captions.vtt"}""")),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertIs<EpisodeDownloadResultModel.Success>(result)
        assertEquals(
            listOf(
                "audio.m4a",
                "captions.vtt",
                "timeline.json",
            ),
            languageFiles("pt-BR"),
        )
        assertEquals(emptyList(), drawingCopies())
    }

    @Test
    fun `GIVEN a drawing and a timeline thumbnail outside the folder WHEN downloading THEN succeeds with none`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondDrawnEpisodes(
                    timeline = testTimeline(media = """{"thumbnail": "../../shared/thumb.jpg"}"""),
                ),
            )

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertEquals(
                listOf(
                    "audio.m4a",
                    "timeline.json",
                ),
                languageFiles("pt-BR"),
            )
            assertEquals(emptyList(), drawingCopies())
        }

    @Test
    fun `GIVEN a drawing and a thumbnail the languages share WHEN downloading THEN leaves the shared one as it is`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondDrawnEpisodes(
                    timeline = testTimeline(media = """{"thumbnail": "../thumb.jpg"}"""),
                ),
            )

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertEquals("$BASE_PATH/thumb.jpg", File(root, "$BASE_PATH_ON_DISK/thumb.jpg").readText())
            assertEquals(emptyList(), drawingCopies())
        }

    @Test
    fun `GIVEN a download stopped while its drawing loads WHEN it ends THEN asks for nothing else and stays pending`() =
        runTest {
            // Given
            val reachedDrawing = CompletableDeferred<Unit>()
            prepareScenario(
                respond = respondDrawnEpisodes(
                    drawing = {
                        reachedDrawing.complete(Unit)
                        awaitCancellation()
                    },
                ),
            )
            val download = async { repository.download(key) {} }
            reachedDrawing.await()

            // When
            download.cancel()
            download.join()

            // Then
            assertTrue(download.isCancelled)
            assertEquals(DRAWING_PATH, workerRequests().last().path)
            assertEquals(emptyList(), dao.rows.value)
            assertTrue(repository.isInterrupted(key))
        }

    @Test
    fun `GIVEN a drawing whose request is cancelled WHEN downloading THEN propagates the cancellation`() = runTest {
        // Given
        prepareScenario(respond = respondDrawnEpisodes(drawing = { throw CancellationException("cancelled") }))

        // When
        val result = runCatching { repository.download(key) {} }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
        assertEquals(DRAWING_PATH, workerRequests().last().path)
    }

    @Test
    fun `GIVEN a stopped download with its drawing on the device WHEN resuming THEN asks for no thumbnail again`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            keepStoppedDownload()
            writeDrawingOnDisk()

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertTrue(
                workerRequests().none { request -> request.path == DRAWING_PATH },
                workerRequests().toString(),
            )
            assertEquals(emptyList(), paintedThumbnailRequests().map(RecordedRequest::url))
            assertEquals(DRAWING_PATH, thumbnailOnDisk("pt-BR").readText())
        }

    @Test
    fun `GIVEN a stopped download with its drawing on the device WHEN resuming THEN counts the drawing in the size`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            savePending()
            writeDrawingOnDisk()

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(
                fileStore.sizeOf(BASE_PATH_ON_DISK),
                assertIs<EpisodeDownloadResultModel.Success>(result).download.sizeBytes,
            )
        }

    @Test
    fun `GIVEN an audio with a known size WHEN downloading THEN progresses from 0 through a tenth to 1`() = runTest {
        // Given
        prepareScenario()
        val progress = mutableListOf<Float>()

        // When
        repository.download(key) { fraction -> progress += fraction }

        // Then
        assertEquals(0f, progress.first())
        assertEquals(1f, progress.last())
        assertEquals(progress.sorted(), progress)
        assertTrue(progress.any { fraction -> abs(fraction - SMALL_FILES_SHARE) < TOLERANCE }, progress.toString())
        assertTrue(
            progress.any { fraction -> fraction > SMALL_FILES_SHARE + TOLERANCE && fraction < 1f - TOLERANCE },
            progress.toString(),
        )
    }

    @Test
    fun `GIVEN an audio without a size WHEN downloading THEN jumps from the small files to 1`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes(audioLength = null))
        val progress = mutableListOf<Float>()

        // When
        repository.download(key) { fraction -> progress += fraction }

        // Then
        assertEquals(0f, progress.first())
        assertEquals(1f, progress.last())
        assertTrue(
            progress.none { fraction -> fraction > SMALL_FILES_SHARE + TOLERANCE && fraction < 1f },
            progress.toString(),
        )
    }

    @Test
    fun `GIVEN an episode missing from the series WHEN downloading it THEN fails as not found and keeps nothing`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val result = repository.download(key.copy(episode = 7)) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NOT_FOUND), result)
            assertEquals(emptyList(), dao.rows.value)
            assertEquals(emptyList(), storedFiles())
        }

    @Test
    fun `GIVEN no connection WHEN downloading THEN fails asking for a connection`() = runTest {
        // Given
        prepareScenario(respond = { throw IOException("offline") })

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN a free user WHEN downloading THEN fails asking for Pro without fetching any file`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                access = {
                    respondJson(
                        content = """{"error":"pro_required"}""",
                        status = HttpStatusCode.Forbidden,
                    )
                },
            ),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.PRO_REQUIRED), result)
        assertEquals(emptyList(), workerRequests())
    }

    @Test
    fun `GIVEN the Worker lacks the audio WHEN downloading THEN fails as not found and removes the files written`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    audioResponse = {
                        respond(
                            content = "",
                            status = HttpStatusCode.NotFound,
                        )
                    },
                ),
            )

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NOT_FOUND), result)
            assertFalse(File(root, BASE_PATH_ON_DISK).exists())
            assertEquals(emptyList(), dao.rows.value)
        }

    @Test
    fun `GIVEN an audio cut short WHEN downloading THEN fails asking for a connection and keeps the bytes to resume`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes(audioLength = 300L * 1024))

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
            assertTrue(repository.isInterrupted(key))
            assertTrue(File(root, BASE_PATH_ON_DISK).walk().any { file -> file.name.endsWith(".resume") })
            assertEquals(emptyList(), dao.rows.value)
        }

    @Test
    fun `GIVEN a full disk WHEN downloading THEN tells there is no room and removes the files written`() = runTest {
        // Given
        prepareScenario(isDiskFullForAudio = true)

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals(EpisodeDownloadResultModel.NoStorage, result)
        assertFalse(File(root, BASE_PATH_ON_DISK).exists())
        assertEquals(emptyList(), dao.rows.value)
    }

    @Test
    fun `GIVEN another language of the version downloaded WHEN a download fails THEN removes only its language`() =
        runTest {
            // Given
            prepareScenario(
                rows = listOf(englishRow()),
                respond = respondEpisodes(
                    audioResponse = {
                        respond(
                            content = "",
                            status = HttpStatusCode.InternalServerError,
                        )
                    },
                ),
            )
            writeImagesOnDisk()
            fileStore.writeText(
                relativePath = "$BASE_PATH_ON_DISK/en/audio.m4a",
                text = "english",
            )

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.SERVER_TROUBLE), result)
            assertFalse(File(root, "$BASE_PATH_ON_DISK/pt-BR").exists())
            assertTrue(File(root, "$BASE_PATH_ON_DISK/images/lamp.webp").exists())
            assertTrue(File(root, "$BASE_PATH_ON_DISK/en/audio.m4a").exists())
        }

    @Test
    fun `GIVEN another language of the version downloading WHEN this download fails THEN keeps the shared pictures`() =
        runTest {
            // Given
            val englishAudioGate = CompletableDeferred<Unit>()
            val episodes = respondEpisodes()
            prepareScenario(
                respond = { request ->
                    when {
                        request.url.encodedPath.endsWith("/pt-BR/audio.m4a") -> respond(
                            content = "",
                            status = HttpStatusCode.InternalServerError,
                        )

                        request.url.encodedPath.endsWith("/en/audio.m4a") -> {
                            englishAudioGate.await()
                            episodes(request)
                        }

                        else -> episodes(request)
                    }
                },
            )
            val english = launch { repository.download(key.copy(language = Language.ENGLISH)) {} }
            runCurrent()

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.SERVER_TROUBLE), result)
            assertTrue(File(root, "$BASE_PATH_ON_DISK/images/lamp.webp").exists())
            englishAudioGate.complete(Unit)
            english.join()
            assertEquals(listOf("en"), dao.rows.value.map(EpisodeDownloadEntity::language))
        }

    @Test
    fun `GIVEN a timeline whose audio is outside the folder of the grant WHEN downloading THEN fails`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                timeline = testTimeline(media = """{"audio": "../../shared/audio.m4a"}"""),
            ),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.UNAVAILABLE), result)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `GIVEN an episode already downloaded WHEN downloading it again fails THEN keeps its files and row`() = runTest {
        // Given
        val row = portugueseRow()
        prepareScenario(
            rows = listOf(row),
            respond = failingPictures(),
        )
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
            text = "kept",
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.SERVER_TROUBLE), result)
        assertEquals("kept", fileStore.readTextOrNull("$BASE_PATH_ON_DISK/pt-BR/audio.m4a"))
        assertEquals(listOf(row), dao.rows.value)
    }

    @Test
    fun `GIVEN a stopped download WHEN discarding it THEN removes the files written and saves no row`() = runTest {
        // Given
        val reachedAudio = CompletableDeferred<Unit>()
        prepareScenario(
            respond = respondEpisodes(
                audioResponse = {
                    reachedAudio.complete(Unit)
                    awaitCancellation()
                },
            ),
        )
        val download = async { repository.download(key) {} }
        reachedAudio.await()
        download.cancel()
        download.join()

        // When
        repository.discardInterrupted(key)

        // Then
        assertTrue(download.isCancelled)
        assertFalse(File(root, BASE_PATH_ON_DISK).exists())
        assertEquals(emptyList(), dao.rows.value)
        assertFalse(repository.isInterrupted(key))
    }

    @Test
    fun `GIVEN a grant without a folder WHEN downloading THEN fails as unavailable and writes nothing`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                access = { respondJson(accessResponse(baseUrl = "https://media.test/")) },
            ),
        )

        // When
        val result = repository.download(key) {}

        // Then
        assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.UNAVAILABLE), result)
        assertEquals(emptyList(), storedFiles())
    }

    @Test
    fun `GIVEN a platform without a file system WHEN downloading THEN fails as unavailable without any request`() =
        runTest {
            // Given
            prepareScenario(hasDirectory = false)

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.UNAVAILABLE), result)
            assertEquals(emptyList(), requests)
            assertFalse(repository.isSupported)
        }

    @Test
    fun `GIVEN the last language of a version WHEN deleting it THEN removes the row and the whole version folder`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            writeImagesOnDisk()
            fileStore.writeText(
                relativePath = "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
                text = "a",
            )

            // When
            repository.delete(key)

            // Then
            assertEquals(emptyList(), dao.rows.value)
            assertFalse(File(root, BASE_PATH_ON_DISK).exists())
        }

    @Test
    fun `GIVEN the last download of a book WHEN deleting it THEN removes the copy of its series`() = runTest {
        // Given
        prepareScenario(rows = listOf(portugueseRow()))
        fileStore.writeText(
            relativePath = "series/genesis.json",
            text = "{}",
        )

        // When
        repository.delete(key)

        // Then
        assertFalse(File(root, "series/genesis.json").exists())
    }

    @Test
    fun `GIVEN another episode of the book downloaded WHEN deleting one THEN keeps the copy of its series`() = runTest {
        // Given
        val otherEpisode = portugueseRow().copy(
            episode = 2,
            basePath = "podcasts/genesis/02/v1",
        )
        prepareScenario(
            rows = listOf(
                portugueseRow(),
                otherEpisode,
            ),
        )
        fileStore.writeText(
            relativePath = "series/genesis.json",
            text = "{}",
        )

        // When
        repository.delete(key)

        // Then
        assertTrue(File(root, "series/genesis.json").exists())
    }

    @Test
    fun `GIVEN files no download owns WHEN removing orphans THEN keeps only what the downloads own`() = runTest {
        // Given
        prepareScenario(rows = listOf(portugueseRow()))
        writeImagesOnDisk()
        listOf(
            "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
            "$BASE_PATH_ON_DISK/en/audio.m4a",
            "$BASE_PATH_ON_DISK/pt-BR/timeline.json.part",
            "podcasts/genesis/02/v1/images/lamp.webp",
            "podcasts/exodus/00/v3/es/audio.m4a",
            "series/genesis.json",
            "series/exodus.json",
        ).forEach { path ->
            fileStore.writeText(
                relativePath = path,
                text = "x",
            )
        }

        // When
        repository.removeOrphans()

        // Then
        assertEquals(
            listOf(
                "$BASE_PATH_ON_DISK/images/burning bush.webp",
                "$BASE_PATH_ON_DISK/images/egypt.webp",
                "$BASE_PATH_ON_DISK/images/lamp.webp",
                "$BASE_PATH_ON_DISK/images/origins.webp",
                "$BASE_PATH_ON_DISK/images/path.webp",
                "$BASE_PATH_ON_DISK/images/tents.webp",
                "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
                "series/genesis.json",
            ),
            root
                .walkTopDown()
                .filter(File::isFile)
                .map { file -> file.relativeTo(root).invariantSeparatorsPath }
                .sorted()
                .toList(),
        )
    }

    @Test
    fun `GIVEN no file store WHEN removing orphans THEN does nothing`() = runTest {
        // Given
        prepareScenario(hasDirectory = false)

        // When
        repository.removeOrphans()

        // Then
        assertFalse(root.exists())
    }

    @Test
    fun `GIVEN another language stopped in the version WHEN deleting the last download THEN keeps its folder`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            writeImagesOnDisk()
            fileStore.writeText(
                relativePath = "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
                text = "a",
            )
            savePending(language = "en")
            File(root, "$BASE_PATH_ON_DISK/en/audio.m4a.resume").apply {
                parentFile.mkdirs()
                writeText("kept")
            }

            // When
            repository.delete(key)

            // Then
            assertFalse(File(root, "$BASE_PATH_ON_DISK/pt-BR").exists())
            assertEquals("kept", File(root, "$BASE_PATH_ON_DISK/en/audio.m4a.resume").readText())
            assertTrue(File(root, "$BASE_PATH_ON_DISK/images/lamp.webp").exists())
        }

    @Test
    fun `GIVEN another language of the version WHEN deleting one THEN removes only its language folder`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                portugueseRow(),
                englishRow(),
            ),
        )
        writeImagesOnDisk()
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
            text = "a",
        )
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/en/audio.m4a",
            text = "b",
        )

        // When
        repository.delete(key)

        // Then
        assertEquals(listOf(englishRow()), dao.rows.value)
        assertFalse(File(root, "$BASE_PATH_ON_DISK/pt-BR").exists())
        assertTrue(File(root, "$BASE_PATH_ON_DISK/en/audio.m4a").exists())
        assertTrue(File(root, "$BASE_PATH_ON_DISK/images/lamp.webp").exists())
    }

    @Test
    fun `GIVEN an episode not downloaded WHEN deleting it THEN leaves the other downloads alone`() = runTest {
        // Given
        prepareScenario(rows = listOf(englishRow()))
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/en/audio.m4a",
            text = "b",
        )

        // When
        repository.delete(key)

        // Then
        assertEquals(listOf(englishRow()), dao.rows.value)
        assertTrue(File(root, "$BASE_PATH_ON_DISK/en/audio.m4a").exists())
    }

    @Test
    fun `GIVEN several downloads WHEN deleting all THEN clears the rows and every file`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                portugueseRow(),
                englishRow(),
            ),
        )
        writeImagesOnDisk()
        fileStore.writeText(
            relativePath = "series/genesis.json",
            text = "{}",
        )

        // When
        repository.deleteAll()

        // Then
        assertEquals(emptyList(), dao.rows.value)
        assertTrue(root.walkTopDown().none(File::isFile))
    }

    @Test
    fun `GIVEN a platform without a file system WHEN deleting all THEN clears the rows`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(portugueseRow()),
            hasDirectory = false,
        )

        // When
        repository.deleteAll()

        // Then
        assertEquals(emptyList(), dao.rows.value)
    }

    @Test
    fun `GIVEN rows with an unknown book or language WHEN observing the downloads THEN drops them`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                portugueseRow(),
                portugueseRow().copy(book = "narnia"),
                portugueseRow().copy(language = "fr"),
            ),
        )

        // When
        val downloads = repository.observeDownloads().first()

        // Then
        assertEquals(
            listOf(
                EpisodeDownloadModel(
                    key = key,
                    version = 1,
                    // Why: measured on the device, where this test wrote no file.
                    sizeBytes = 0L,
                    downloadedAtEpochMillis = NOW,
                ),
            ),
            downloads,
        )
    }

    @Test
    fun `GIVEN a downloaded episode WHEN finding its media THEN plays it from device file URLs that never expire`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            writeDownloadOnDisk()
            val requestsBefore = requests.size

            // When
            val media = repository.findMediaOrNull(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                fetchPublishedVersion = { null },
            )

            // Then
            assertNotNull(media)
            assertEquals(fileStore.toFileUrl("$BASE_PATH_ON_DISK/pt-BR/audio.m4a"), media.audioUrl)
            assertEquals(fileStore.toFileUrl("$BASE_PATH_ON_DISK/pt-BR/captions.vtt"), media.subtitlesUrl)
            assertEquals(
                fileStore.toFileUrl("$BASE_PATH_ON_DISK/images/burning bush.webp"),
                media.timeline.scenes
                    .map(TimelineSceneModel::imageUrl)
                    .first { url -> url.contains("burning") },
            )
            assertFalse(media.audioUrl.contains("grant"))
            assertEquals(Long.MAX_VALUE, media.expiresAtEpochMillis)
            assertEquals(File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").absolutePath, media.audioFilePath)
            assertEquals(requestsBefore, requests.size)
        }

    @Test
    fun `GIVEN a download of a version the server replaced WHEN finding its media THEN returns null and keeps it`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            writeDownloadOnDisk()

            // When
            val media = repository.findMediaOrNull(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                fetchPublishedVersion = { 2 },
            )

            // Then
            assertNull(media)
            assertEquals(listOf(portugueseRow()), dao.rows.value)
            assertTrue(File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").exists())
        }

    @Test
    fun `GIVEN a download the player cannot read WHEN discarding its media THEN removes the download`() = runTest {
        // Given
        prepareScenario(rows = listOf(portugueseRow()))
        writeDownloadOnDisk()

        // When
        repository.discardMedia(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertTrue(dao.rows.value.isEmpty())
        assertFalse(File(root, BASE_PATH_ON_DISK).exists())
    }

    @Test
    fun `GIVEN two languages of one version WHEN listing them THEN counts the shared pictures once`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(
                portugueseRow(),
                englishRow().copy(downloadedAtEpochMillis = NOW - 1),
            ),
        )
        writeDownloadOnDisk()
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/en/audio.m4a",
            text = "english audio",
        )

        // When
        val downloads = repository.observeDownloads().first()

        // Then
        val picturesSize = fileStore.sizeOf("$BASE_PATH_ON_DISK/images")
        assertEquals(
            listOf(
                fileStore.sizeOf("$BASE_PATH_ON_DISK/pt-BR") + picturesSize,
                fileStore.sizeOf("$BASE_PATH_ON_DISK/en"),
            ),
            downloads.map(EpisodeDownloadModel::sizeBytes),
        )
    }

    @Test
    fun `GIVEN the language that brought the pictures deleted WHEN listing the other THEN it counts them`() = runTest {
        // Given
        prepareScenario(rows = listOf(englishRow()))
        writeImagesOnDisk()
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/en/audio.m4a",
            text = "english audio",
        )

        // When
        val downloads = repository.observeDownloads().first()

        // Then
        assertEquals(
            listOf(fileStore.sizeOf(BASE_PATH_ON_DISK)),
            downloads.map(EpisodeDownloadModel::sizeBytes),
        )
    }

    @Test
    fun `GIVEN rows of an unknown book WHEN removing orphans THEN deletes them and their files`() = runTest {
        // Given
        val unknownBook = portugueseRow().copy(
            book = "apocrypha",
            basePath = "podcasts/apocrypha/01/v1",
        )
        prepareScenario(rows = listOf(unknownBook))
        fileStore.writeText(
            relativePath = "podcasts/apocrypha/01/v1/pt-BR/audio.m4a",
            text = "x",
        )

        // When
        repository.removeOrphans()

        // Then
        assertTrue(dao.rows.value.isEmpty())
        assertFalse(File(root, "podcasts/apocrypha/01/v1").exists())
    }

    @Test
    fun `GIVEN a folder not shaped as a published version WHEN removing orphans THEN keeps it`() = runTest {
        // Given
        prepareScenario()
        fileStore.writeText(
            relativePath = "podcasts/genesis/01/draft/notes.txt",
            text = "x",
        )

        // When
        repository.removeOrphans()

        // Then
        assertTrue(File(root, "podcasts/genesis/01/draft/notes.txt").exists())
    }

    @Test
    fun `GIVEN a download whose audio was removed WHEN finding its media THEN returns null and drops the row`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            writeDownloadOnDisk()
            File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").delete()

            // When
            val media = repository.findMediaOrNull(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                fetchPublishedVersion = { null },
            )

            // Then
            assertNull(media)
            assertEquals(emptyList(), dao.rows.value)
        }

    @Test
    fun `GIVEN a download without its timeline WHEN finding its media THEN returns null and drops the row`() = runTest {
        // Given
        prepareScenario(rows = listOf(portugueseRow()))
        writeDownloadOnDisk()
        File(root, "$BASE_PATH_ON_DISK/pt-BR/timeline.json").delete()

        // When
        val media = repository.findMediaOrNull(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
            fetchPublishedVersion = { null },
        )

        // Then
        assertNull(media)
        assertEquals(emptyList(), dao.rows.value)
    }

    @Test
    fun `GIVEN a download with an unreadable timeline WHEN finding its media THEN returns null and drops the row`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            writeDownloadOnDisk()
            fileStore.writeText(
                relativePath = "$BASE_PATH_ON_DISK/pt-BR/timeline.json",
                text = "not json",
            )

            // When
            val media = repository.findMediaOrNull(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                fetchPublishedVersion = { null },
            )

            // Then
            assertNull(media)
            assertEquals(emptyList(), dao.rows.value)
        }

    @Test
    fun `GIVEN an episode not downloaded WHEN finding its media THEN returns null`() = runTest {
        // Given
        prepareScenario(rows = listOf(englishRow()))

        // When
        val media = repository.findMediaOrNull(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
            fetchPublishedVersion = { null },
        )

        // Then
        assertNull(media)
        assertEquals(listOf(englishRow()), dao.rows.value)
    }

    @Test
    fun `GIVEN a platform without a file system WHEN finding media or series THEN returns null`() = runTest {
        // Given
        prepareScenario(
            rows = listOf(portugueseRow()),
            hasDirectory = false,
        )

        // When
        val media = repository.findMediaOrNull(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
            fetchPublishedVersion = { null },
        )
        val series = repository.findSeriesOrNull("genesis")

        // Then
        assertNull(media)
        assertNull(series)
    }

    @Test
    fun `GIVEN a stored series copy WHEN finding the series THEN decodes it`() = runTest {
        // Given
        prepareScenario()
        fileStore.writeText(
            relativePath = "series/genesis.json",
            text = readFixture("genesis-series.json"),
        )

        // When
        val series = repository.findSeriesOrNull("genesis")

        // Then
        assertEquals(
            json.decodeFromString(SeriesDto.serializer(), readFixture("genesis-series.json")),
            series,
        )
    }

    @Test
    fun `GIVEN an unreadable series copy WHEN finding the series THEN returns null`() = runTest {
        // Given
        prepareScenario()
        fileStore.writeText(
            relativePath = "series/genesis.json",
            text = "not json",
        )

        // When
        val series = repository.findSeriesOrNull("genesis")

        // Then
        assertNull(series)
    }

    @Test
    fun `GIVEN no series copy WHEN finding the series THEN returns null`() = runTest {
        // Given
        prepareScenario()

        // When
        val series = repository.findSeriesOrNull("genesis")

        // Then
        assertNull(series)
    }

    @Test
    fun `GIVEN a download under way WHEN checking the stopped downloads THEN it is recorded as pending`() = runTest {
        // Given
        val reachedAudio = CompletableDeferred<Unit>()
        prepareScenario(
            respond = respondEpisodes(
                audioResponse = {
                    reachedAudio.complete(Unit)
                    awaitCancellation()
                },
            ),
        )
        backgroundScope.launch { repository.download(key) {} }
        reachedAudio.await()

        // When
        val interrupted = repository.fetchInterrupted()

        // Then
        assertEquals(listOf(key), interrupted)
        assertTrue(repository.isInterrupted(key))
    }

    @Test
    fun `GIVEN a download that succeeds WHEN checking the stopped downloads THEN it is no longer pending`() = runTest {
        // Given
        prepareScenario()

        // When
        repository.download(key) {}

        // Then
        assertFalse(repository.isInterrupted(key))
        assertEquals(emptyList(), repository.fetchInterrupted())
        assertFalse(File(root, "pending").listFiles().orEmpty().any(File::isFile))
    }

    @Test
    fun `GIVEN a download stopped by the app WHEN it ends THEN stays pending and keeps its files without a row`() =
        runTest {
            // Given
            val reachedAudio = CompletableDeferred<Unit>()
            prepareScenario(
                respond = respondEpisodes(
                    audioResponse = {
                        reachedAudio.complete(Unit)
                        awaitCancellation()
                    },
                ),
            )
            val download = async { repository.download(key) {} }
            reachedAudio.await()

            // When
            download.cancel()
            download.join()

            // Then
            assertTrue(repository.isInterrupted(key))
            assertEquals(emptyList(), dao.rows.value)
            assertTrue(File(root, "$BASE_PATH_ON_DISK/images/lamp.webp").exists())
            assertFalse(File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").exists())
        }

    @Test
    fun `GIVEN kept audio bytes WHEN resuming the download THEN asks only for the rest`() = runTest {
        // Given
        val audioRanges = mutableListOf<String?>()
        prepareScenario(respond = respondAudioRanges(audioRanges = audioRanges))
        keepStoppedDownload()

        // When
        repository.download(key) {}

        // Then
        assertEquals(listOf<String?>("bytes=$KEPT_AUDIO_BYTES-"), audioRanges)
    }

    @Test
    fun `GIVEN kept audio bytes WHEN the server continues them THEN saves the whole audio and its row`() = runTest {
        // Given
        prepareScenario(respond = respondAudioRanges(audioRanges = mutableListOf()))
        keepStoppedDownload()

        // When
        val result = repository.download(key) {}

        // Then
        assertIs<EpisodeDownloadResultModel.Success>(result)
        assertContentEquals(audio, File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").readBytes())
        assertFalse(File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a.resume").exists())
        assertEquals(listOf("pt-BR"), dao.rows.value.map(EpisodeDownloadEntity::language))
        assertFalse(repository.isInterrupted(key))
    }

    @Test
    fun `GIVEN kept audio bytes WHEN the server ignores the range THEN saves the audio from its start`() = runTest {
        // Given
        prepareScenario(
            respond = respondAudioRanges(
                audioRanges = mutableListOf(),
                rangeStatus = HttpStatusCode.OK,
            ),
        )
        keepStoppedDownload()

        // When
        repository.download(key) {}

        // Then
        assertContentEquals(audio, File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").readBytes())
    }

    @Test
    fun `GIVEN kept audio bytes the server refuses to continue WHEN resuming THEN downloads the whole audio again`() =
        runTest {
            // Given
            val audioRanges = mutableListOf<String?>()
            prepareScenario(
                respond = respondAudioRanges(
                    audioRanges = audioRanges,
                    rangeStatus = HttpStatusCode.RequestedRangeNotSatisfiable,
                ),
            )
            keepStoppedDownload()

            // When
            val result = repository.download(key) {}

            // Then
            assertIs<EpisodeDownloadResultModel.Success>(result)
            assertEquals(
                listOf(
                    "bytes=$KEPT_AUDIO_BYTES-",
                    null,
                ),
                audioRanges,
            )
            assertContentEquals(audio, File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").readBytes())
        }

    @Test
    fun `GIVEN an audio moved in place before the app stopped WHEN resuming THEN counts it in the size`() = runTest {
        // Given
        prepareScenario()
        savePending()
        File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").apply {
            parentFile.mkdirs()
            writeBytes(audio)
        }

        // When
        val result = repository.download(key) {}

        // Then
        val versionSize = fileStore.sizeOf(BASE_PATH_ON_DISK)
        assertEquals(versionSize, assertIs<EpisodeDownloadResultModel.Success>(result).download.sizeBytes)
    }

    @Test
    fun `GIVEN kept audio bytes WHEN resuming the download THEN the progress counts them`() = runTest {
        // Given
        prepareScenario(respond = respondAudioRanges(audioRanges = mutableListOf()))
        keepStoppedDownload()
        val progress = mutableListOf<Float>()
        val keptShare = SMALL_FILES_SHARE + (1 - SMALL_FILES_SHARE) * KEPT_AUDIO_BYTES.toFloat() / audio.size

        // When
        repository.download(key) { fraction -> progress += fraction }

        // Then
        assertEquals(1f, progress.last())
        assertTrue(
            progress.none { fraction -> fraction > SMALL_FILES_SHARE + TOLERANCE && fraction < keptShare - TOLERANCE },
            progress.toString(),
        )
        assertTrue(
            progress.any { fraction -> fraction >= keptShare - TOLERANCE && fraction < 1f - TOLERANCE },
            progress.toString(),
        )
    }

    @Test
    fun `GIVEN a download that fails WHEN it ends THEN it is no longer pending`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                audioResponse = {
                    respond(
                        content = "",
                        status = HttpStatusCode.NotFound,
                    )
                },
            ),
        )

        // When
        repository.download(key) {}

        // Then
        assertFalse(repository.isInterrupted(key))
        assertEquals(emptyList(), repository.fetchInterrupted())
    }

    @Test
    fun `GIVEN a stopped download of a user who lost Pro WHEN resuming it THEN fails and gives up its kept bytes`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    access = {
                        respondJson(
                            content = """{"error":"pro_required"}""",
                            status = HttpStatusCode.Forbidden,
                        )
                    },
                ),
            )
            keepStoppedDownload()

            // When
            val result = repository.download(key) {}

            // Then
            assertEquals(EpisodeDownloadResultModel.Failed(EpisodeFailureModel.PRO_REQUIRED), result)
            assertFalse(repository.isInterrupted(key))
            assertFalse(File(root, BASE_PATH_ON_DISK).exists())
        }

    @Test
    fun `GIVEN a stopped download of an older version WHEN resuming it THEN removes the bytes kept for that version`() =
        runTest {
            // Given
            prepareScenario()
            keepStoppedDownload(basePath = OLD_BASE_PATH_ON_DISK)

            // When
            repository.download(key) {}

            // Then
            assertFalse(File(root, OLD_BASE_PATH_ON_DISK).exists())
            assertContentEquals(audio, File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a").readBytes())
        }

    @Test
    fun `GIVEN a downloaded row owning the older version WHEN resuming a newer one THEN keeps the older files`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow().copy(basePath = OLD_BASE_PATH_ON_DISK)))
            keepStoppedDownload(basePath = OLD_BASE_PATH_ON_DISK)
            fileStore.writeText(
                relativePath = "$OLD_BASE_PATH_ON_DISK/pt-BR/timeline.json",
                text = "{}",
            )

            // When
            repository.download(key) {}

            // Then
            assertTrue(File(root, "$OLD_BASE_PATH_ON_DISK/pt-BR/timeline.json").exists())
        }

    @Test
    fun `GIVEN stopped downloads WHEN fetching them THEN lists their keys from the oldest`() = runTest {
        // Given
        prepareScenario()
        savePending(
            language = "en",
            startedAtEpochMillis = NOW + 1,
        )
        savePending(startedAtEpochMillis = NOW)

        // When
        val interrupted = repository.fetchInterrupted()

        // Then
        assertEquals(
            listOf(
                key,
                key.copy(language = Language.ENGLISH),
            ),
            interrupted,
        )
    }

    @Test
    fun `GIVEN stopped downloads of an unknown book or language WHEN fetching them THEN drops and deletes them`() =
        runTest {
            // Given
            prepareScenario()
            savePending(book = "unknown-book")
            savePending(language = "xx")

            // When
            val interrupted = repository.fetchInterrupted()

            // Then
            assertEquals(emptyList(), interrupted)
            assertFalse(File(root, "pending").listFiles().orEmpty().any(File::isFile))
        }

    @Test
    fun `GIVEN a stopped download whose row was already saved WHEN fetching them THEN drops and deletes it`() =
        runTest {
            // Given
            prepareScenario(rows = listOf(portugueseRow()))
            savePending(basePath = BASE_PATH_ON_DISK)

            // When
            val interrupted = repository.fetchInterrupted()

            // Then
            assertEquals(emptyList(), interrupted)
            assertFalse(repository.isInterrupted(key))
        }

    @Test
    fun `GIVEN a stopped download with a row of another version WHEN fetching them THEN lists it`() = runTest {
        // Given
        prepareScenario(rows = listOf(portugueseRow().copy(basePath = OLD_BASE_PATH_ON_DISK)))
        savePending(basePath = BASE_PATH_ON_DISK)

        // When
        val interrupted = repository.fetchInterrupted()

        // Then
        assertEquals(listOf(key), interrupted)
    }

    @Test
    fun `GIVEN a platform without a file system WHEN checking the stopped downloads THEN there are none`() = runTest {
        // Given
        prepareScenario(hasDirectory = false)

        // When
        val interrupted = repository.fetchInterrupted()

        // Then
        assertEquals(emptyList(), interrupted)
        assertFalse(repository.isInterrupted(key))
    }

    @Test
    fun `GIVEN a platform without a file system WHEN discarding a stopped download THEN does nothing`() = runTest {
        // Given
        prepareScenario(hasDirectory = false)

        // When
        val result = runCatching { repository.discardInterrupted(key) }

        // Then
        assertTrue(result.isSuccess)
        assertFalse(root.exists())
    }

    @Test
    fun `GIVEN a stopped download before its grant WHEN discarding it THEN forgets it`() = runTest {
        // Given
        prepareScenario()
        savePending(basePath = null)

        // When
        repository.discardInterrupted(key)

        // Then
        assertFalse(repository.isInterrupted(key))
    }

    @Test
    fun `GIVEN a stopped download kept bytes WHEN discarding it THEN removes them`() = runTest {
        // Given
        prepareScenario()
        keepStoppedDownload()

        // When
        repository.discardInterrupted(key)

        // Then
        assertFalse(repository.isInterrupted(key))
        assertFalse(File(root, BASE_PATH_ON_DISK).exists())
    }

    @Test
    fun `GIVEN a stopped download whose folder a row owns WHEN discarding it THEN keeps the files`() = runTest {
        // Given
        prepareScenario(rows = listOf(portugueseRow()))
        keepStoppedDownload()

        // When
        repository.discardInterrupted(key)

        // Then
        assertFalse(repository.isInterrupted(key))
        assertTrue(File(root, "$BASE_PATH_ON_DISK/pt-BR/audio.m4a.resume").exists())
    }

    @Test
    fun `GIVEN a stopped download WHEN removing orphans THEN keeps its folder and kept bytes`() = runTest {
        // Given
        prepareScenario()
        keepStoppedDownload()
        writeImagesOnDisk()
        listOf(
            "$BASE_PATH_ON_DISK/pt-BR/captions.vtt.part",
            "$BASE_PATH_ON_DISK/en/audio.m4a.resume",
            "podcasts/genesis/02/v1/pt-BR/audio.m4a.resume",
        ).forEach { path ->
            File(root, path).apply {
                parentFile.mkdirs()
                writeText("x")
            }
        }

        // When
        repository.removeOrphans()

        // Then
        assertEquals(
            listOf(
                "pending/genesis_1_pt-BR.json",
                "$BASE_PATH_ON_DISK/images/burning bush.webp",
                "$BASE_PATH_ON_DISK/images/egypt.webp",
                "$BASE_PATH_ON_DISK/images/lamp.webp",
                "$BASE_PATH_ON_DISK/images/origins.webp",
                "$BASE_PATH_ON_DISK/images/path.webp",
                "$BASE_PATH_ON_DISK/images/tents.webp",
                "$BASE_PATH_ON_DISK/pt-BR/audio.m4a.resume",
            ),
            storedFiles(),
        )
    }

    @Test
    fun `GIVEN stopped downloads WHEN deleting all THEN forgets them`() = runTest {
        // Given
        prepareScenario()
        keepStoppedDownload()

        // When
        repository.deleteAll()

        // Then
        assertEquals(emptyList(), repository.fetchInterrupted())
        assertFalse(repository.isInterrupted(key))
    }

    private suspend fun savePending(
        book: String = "genesis",
        language: String = "pt-BR",
        basePath: String? = BASE_PATH_ON_DISK,
        startedAtEpochMillis: Long = NOW,
    ) {
        pendingStore.upsert(
            EpisodePendingDownloadDto(
                book = book,
                episode = 1,
                language = language,
                basePath = basePath,
                startedAtEpochMillis = startedAtEpochMillis,
            ),
        )
    }

    // Why: what a download the app stopped halfway through its audio leaves behind.
    private suspend fun keepStoppedDownload(basePath: String = BASE_PATH_ON_DISK) {
        savePending(basePath = basePath)
        File(root, "$basePath/pt-BR/audio.m4a.resume").apply {
            parentFile.mkdirs()
            writeBytes(audio.copyOfRange(0, KEPT_AUDIO_BYTES.toInt()))
        }
    }

    private suspend fun writeDrawingOnDisk() {
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/pt-BR/thumb.jpg",
            text = DRAWING_PATH,
        )
    }

    private fun respondAudioRanges(
        audioRanges: MutableList<String?>,
        rangeStatus: HttpStatusCode = HttpStatusCode.PartialContent,
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData {
        val episodes = respondEpisodes()
        return { request ->
            val range = request.headers[HttpHeaders.Range]
            if (request.url.encodedPath.endsWith("/audio.m4a")) audioRanges += range
            val offset = range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt()
            when {
                !request.url.encodedPath.endsWith("/audio.m4a") || offset == null -> episodes(request)

                rangeStatus == HttpStatusCode.PartialContent -> {
                    val rest = audio.copyOfRange(offset, audio.size)
                    respond(
                        content = rest,
                        status = HttpStatusCode.PartialContent,
                        headers = headersOf(
                            HttpHeaders.ContentLength to listOf(rest.size.toString()),
                            HttpHeaders.ContentRange to listOf("bytes $offset-${audio.size - 1}/${audio.size}"),
                        ),
                    )
                }

                rangeStatus == HttpStatusCode.OK -> episodes(request)

                else -> respond(
                    content = "",
                    status = rangeStatus,
                )
            }
        }
    }

    private suspend fun writeImagesOnDisk() {
        listOf("burning bush", "egypt", "lamp", "origins", "path", "tents").forEach { image ->
            fileStore.writeText(
                relativePath = "$BASE_PATH_ON_DISK/images/$image.webp",
                text = image,
            )
        }
    }

    private suspend fun writeDownloadOnDisk() {
        writeImagesOnDisk()
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/pt-BR/timeline.json",
            text = testTimeline(),
        )
        fileStore.writeText(
            relativePath = "$BASE_PATH_ON_DISK/pt-BR/audio.m4a",
            text = "audio",
        )
    }

    private fun storedFiles(): List<String> = root
        .walkTopDown()
        .filter(File::isFile)
        .map { file -> file.relativeTo(root).invariantSeparatorsPath }
        .sorted()
        .toList()

    // Every picture is served with its own path as its bytes, so its text tells which one was kept.
    private fun thumbnailOnDisk(languageTag: String): File = File(root, "$BASE_PATH_ON_DISK/$languageTag/thumb.jpg")

    private fun drawingCopies(): List<String> =
        storedFiles().filter { path -> File(root, path).readText() == DRAWING_PATH }

    private fun languageFiles(languageTag: String): List<String> =
        File(root, "$BASE_PATH_ON_DISK/$languageTag").list().orEmpty().sorted()

    private fun portugueseRow(): EpisodeDownloadEntity = EpisodeDownloadEntity(
        book = "genesis",
        episode = 1,
        language = "pt-BR",
        version = 1,
        basePath = BASE_PATH_ON_DISK,
        sizeBytes = 1_000L,
        downloadedAtEpochMillis = NOW,
    )

    private fun englishRow(): EpisodeDownloadEntity = portugueseRow().copy(language = "en")

    private fun functionRequests(): List<RecordedRequest> = requests.filter { request -> request.host == SUPABASE_HOST }

    private fun workerRequests(): List<RecordedRequest> = requests.filter { request -> request.host == MEDIA_HOST }

    // The one the timeline names (thumb.jpg) and the one the lists show for a plan with no drawing (thumbnail.webp).
    private fun paintedThumbnailRequests(): List<RecordedRequest> = workerRequests().filter { request ->
        request.path.endsWith("/thumb.jpg") || request.path.endsWith("/thumbnail.webp")
    }

    private fun respondEpisodes(
        access: MockRequestHandleScope.() -> HttpResponseData = { respondJson(accessResponse(baseUrl = "$BASE_URL/")) },
        timeline: String = testTimeline(),
        series: String = """{"series": ${readFixture("genesis-series.json")}}""",
        audioLength: Long? = audio.size.toLong(),
        audioResponse: suspend MockRequestHandleScope.() -> HttpResponseData = {
            respond(
                content = audio,
                status = HttpStatusCode.OK,
                headers = audioLength
                    ?.let { length -> headersOf(HttpHeaders.ContentLength, length.toString()) }
                    ?: headersOf(),
            )
        },
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { request ->
        if (request.url.host == MEDIA_HOST) {
            val path = request.url.encodedPath
            when {
                path.endsWith("/timeline.json") -> respondJson(timeline)

                path.endsWith("/audio.m4a") -> audioResponse()

                else -> respond(
                    content = path.toByteArray(),
                    status = HttpStatusCode.OK,
                )
            }
        } else {
            val body = request.body.toByteArray().decodeToString()
            if (body.contains(""""action":"series"""")) {
                respondJson(series)
            } else {
                access()
            }
        }
    }

    private fun respondDrawnEpisodes(
        timeline: String = testTimeline(),
        drawing: suspend MockRequestHandleScope.() -> HttpResponseData = { respond(DRAWING_PATH) },
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData {
        val episodes = respondEpisodes(
            timeline = timeline,
            series = withMediaBaseUrl(drawnSeries()),
        )
        return { request -> if (request.url.encodedPath == DRAWING_PATH) drawing() else episodes(request) }
    }

    private fun withMediaBaseUrl(series: String): String =
        """{"media_base_url": "https://$MEDIA_HOST/", "series": $series}"""

    // Episode 1 in two languages with one drawing, which sits in another version's folder than its files.
    private fun drawnSeries(): String = readFixture("genesis-series.json")
        .replaceFirst(
            oldValue = """"path": "01/v1"""",
            newValue = """"path": "01/v1", "thumbnail": "01/v3/cover.webp"""",
        ).replaceFirst(
            oldValue = """{"title": "No princípio", "seconds": 800}""",
            newValue = """{"title": "No princípio", "seconds": 800}, """ +
                """"en": {"title": "In the beginning", "seconds": 790}""",
        )

    private fun failingPictures(): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData {
        val episodes = respondEpisodes()
        return { request ->
            if (request.url.encodedPath.contains("/images/")) {
                respond(
                    content = "",
                    status = HttpStatusCode.InternalServerError,
                )
            } else {
                episodes(request)
            }
        }
    }

    private fun accessResponse(baseUrl: String): String =
        """{"base_url":"$baseUrl","grant":"tok","expires_at":"2026-12-07T11:00:00Z"}"""

    // Why: the fixture with subtitles, a thumbnail, a repeated picture and a picture whose name holds a space.
    private fun testTimeline(media: String = """{"subtitles": "captions.vtt", "thumbnail": "thumb.jpg"}"""): String =
        readFixture("genesis-00-pt-BR-timeline.json")
            .replace(""""image": "scribe"""", """"image": "lamp"""")
            .replace(""""image": "exodus"""", """"image": "burning bush"""")
            .replaceFirst("{", """{"media": $media,""")

    private fun readFixture(name: String): String = requireNotNull(javaClass.getResource("/fixtures/$name")).readText()

    private class RecordedRequest(
        val host: String,
        val path: String,
        val url: String,
        val body: String,
    ) {
        override fun toString(): String = url
    }

    private fun prepareScenario(
        rows: List<EpisodeDownloadEntity> = emptyList(),
        respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = respondEpisodes(),
        hasDirectory: Boolean = true,
        isDiskFullForAudio: Boolean = false,
    ) {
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
                        url = request.url.toString(),
                        body = request.body.toByteArray().decodeToString(),
                    )
                    respond(request)
                }
            },
        )
        val client = createSupabaseClient(
            supabaseUrl = "https://$SUPABASE_HOST",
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
        val languageMapper = EpisodeLanguageMapper()
        val bookSlugMapper = BookSlugMapper()
        val urlBuilder = EpisodeUrlBuilder()
        val mediaOrigin = EpisodeMediaOrigin()
        val remoteDataSource = EpisodesRemoteDataSourceImpl(
            functions = client.functions,
            httpClient = HttpClient(engine),
            appCheckTokenProvider = { null },
            freshSessionRunner = FreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = { RemoteSessionState.ACTIVE },
                currentTimestampProvider = { NOW },
            ),
            json = json,
            mediaOrigin = mediaOrigin,
        )
        val realStore = EpisodeDownloadFileStoreImpl(
            directory = EpisodeDownloadDirectory(if (hasDirectory) Path(root.absolutePath) else null),
            dispatcher = Dispatchers.Unconfined,
        )
        fileStore = if (isDiskFullForAudio) DiskFullForAudioStore(realStore) else realStore
        dao = FakeEpisodeDownloadDao(rows)
        pendingStore = EpisodePendingDownloadStore(
            fileStore = fileStore,
            json = json,
        )
        repository = EpisodeDownloadRepositoryImpl(
            dao = dao,
            pendingStore = pendingStore,
            fileStore = fileStore,
            remoteDataSource = remoteDataSource,
            filesDownloader = EpisodeFilesDownloader(
                fileStore = fileStore,
                remoteDataSource = remoteDataSource,
                urlBuilder = urlBuilder,
            ),
            seriesFetcher = EpisodeSeriesFetcher(
                remoteDataSource = remoteDataSource,
                currentTimestampProvider = { NOW },
            ),
            seriesMapper = SeriesMapper(
                languageMapper = languageMapper,
                mediaOrigin = mediaOrigin,
                bookSlugMapper = bookSlugMapper,
            ),
            accessRequester = EpisodeAccessRequester(
                remoteDataSource = remoteDataSource,
                bookSlugMapper = bookSlugMapper,
                languageMapper = languageMapper,
            ),
            mediaBuilder = EpisodeMediaBuilder(
                urlBuilder = urlBuilder,
                timelineMapper = TimelineMapper(json),
            ),
            urlBuilder = urlBuilder,
            bookSlugMapper = bookSlugMapper,
            languageMapper = languageMapper,
            failureMapper = EpisodeFailureMapper(findConnectionFailureCause = ::findOfflineCause),
            currentTimestampProvider = { NOW },
            json = json,
        )
    }

    private companion object {
        const val NOW = 1_765_100_000_000L
        const val SUPABASE_HOST = "project.supabase.co"
        const val MEDIA_HOST = "media.test"
        const val BASE_PATH = "/podcasts/genesis/01/v1"
        const val BASE_PATH_ON_DISK = "podcasts/genesis/01/v1"
        const val BASE_URL = "https://$MEDIA_HOST$BASE_PATH"
        const val DRAWING_PATH = "/podcasts/genesis/01/v3/cover.webp"
        const val SMALL_FILES_SHARE = 0.1f
        const val TOLERANCE = 0.0001f
        const val OLD_BASE_PATH_ON_DISK = "podcasts/genesis/01/v0"
        const val KEPT_AUDIO_BYTES = 120L * 1024
    }
}

// Why: the device runs out of room as the audio, by far the largest file, is written.
private class DiskFullForAudioStore(
    private val delegate: EpisodeDownloadFileStore,
) : EpisodeDownloadFileStore by delegate {
    override suspend fun writeResumableFile(
        relativePath: String,
        write: suspend (Long, (Boolean) -> Sink) -> Unit,
    ) {
        if (relativePath.endsWith("/audio.m4a")) throw EpisodeStorageException(IOException("No space left on device"))
        delegate.writeResumableFile(
            relativePath = relativePath,
            write = write,
        )
    }
}

private fun findOfflineCause(throwable: Throwable): ConnectionFailureCause? =
    ConnectionFailureCause.OFFLINE.takeUnless { throwable is RestException }
