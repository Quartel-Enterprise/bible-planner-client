package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeCatalogStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeMediaOrigin
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeOfflineSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeSeriesFetcher
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSourceImpl
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeStorageException
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeMediaBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.data.mapper.TimelineMapper
import com.quare.bibleplanner.core.episodes.data.mapper.createEpisodesJson
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.fake.FaultyPreferencesDataStore
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.supabase.testing.respondJson
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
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
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class EpisodesRepositoryImplTest {
    private val json = createEpisodesJson(Json { ignoreUnknownKeys = true })
    private val start = Instant.parse("2026-12-07T10:00:00Z").toEpochMilliseconds()
    private var now = start
    private var userId: String? = null
    private var isPro = true
    private val catalogDataStore = FaultyPreferencesDataStore()
    private val drawing = EpisodeImageModel(
        url = "$MEDIA_ORIGIN/podcasts/genesis/01/v3/cover.webp",
        cacheKey = "$MEDIA_ORIGIN/podcasts/genesis/01/v3/cover.webp",
    )
    private lateinit var repository: EpisodesRepositoryImpl
    private lateinit var requests: MutableList<RecordedRequest>

    @Test
    fun `GIVEN a published series WHEN getting it THEN asks the function for the catalog and maps the series`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())

            // When
            val result = repository.fetchSeries(BookId.GEN)

            // Then
            val series = assertIs<EpisodeSeriesResultModel.Success>(result).series
            assertEquals(BookId.GEN, series.bookId)
            assertEquals(16, series.episodeCount)
            assertEquals(
                listOf(
                    0,
                    1,
                ),
                series.episodes.map(EpisodeModel::number),
            )
            assertEquals(
                EpisodeSeriesPartModel(
                    id = "origins",
                    title = "As origens",
                    firstEpisode = 1,
                    lastEpisode = 4,
                ),
                series.parts.first(),
            )
            val request = functionRequests().single()
            assertEquals("/functions/v1/get-episode-access", request.path)
            assertEquals("""{"action":"catalog"}""", request.body)
        }

    @Test
    fun `GIVEN a series fetched less than 5 minutes ago WHEN getting it again THEN answers from memory`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchSeries(BookId.GEN)
        advanceClock(5.minutes - 1.seconds)

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        assertIs<EpisodeSeriesResultModel.Success>(result)
        assertEquals(1, functionRequests().size)
    }

    @Test
    fun `GIVEN a series fetched 5 minutes ago WHEN getting it again THEN asks the function again`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchSeries(BookId.GEN)
        advanceClock(5.minutes)

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        assertIs<EpisodeSeriesResultModel.Success>(result)
        assertEquals(2, functionRequests().size)
    }

    @Test
    fun `GIVEN a catalog with one series that cannot be read WHEN getting it THEN lists the others`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                catalog = {
                    respondJson(
                        catalogResponse("genesis").replace(
                            oldValue = """{"catalog": [""",
                            newValue = """{"catalog": [{"book": "exodus"},""",
                        ),
                    )
                },
            ),
        )

        // When
        val result = repository.fetchCatalog()

        // Then
        val series = assertIs<EpisodeCatalogResultModel.Success>(result).series
        assertEquals(listOf(BookId.GEN), series.map(EpisodeSeriesModel::bookId))
    }

    @Test
    fun `GIVEN the catalog in memory WHEN getting another book THEN answers it without asking again`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchSeries(BookId.GEN)

        // When
        val result = repository.fetchSeries(BookId.SNG)

        // Then
        assertEquals(EpisodeSeriesResultModel.NotPublished, result)
        assertEquals(listOf("""{"action":"catalog"}"""), functionRequests().map(RecordedRequest::body))
    }

    @Test
    fun `GIVEN a book without a published series WHEN getting it THEN it is not published`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                series = {
                    respondJson(
                        content = """{"error":"not_found"}""",
                        status = HttpStatusCode.NotFound,
                    )
                },
            ),
        )

        // When
        val result = repository.fetchSeries(BookId.LEV)

        // Then
        assertEquals(EpisodeSeriesResultModel.NotPublished, result)
    }

    @Test
    fun `GIVEN a book found not published less than 5 minutes ago WHEN getting it again THEN answers from memory`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    series = {
                        respondJson(
                            content = """{"error":"not_found"}""",
                            status = HttpStatusCode.NotFound,
                        )
                    },
                ),
            )
            repository.fetchSeries(BookId.LEV)
            advanceClock(5.minutes - 1.seconds)

            // When
            val result = repository.fetchSeries(BookId.LEV)

            // Then
            assertEquals(EpisodeSeriesResultModel.NotPublished, result)
            assertEquals(1, functionRequests().size)
        }

    @Test
    fun `GIVEN no connection WHEN getting a series THEN fails asking for a connection`() = runTest {
        // Given
        prepareScenario(respond = { throw IOException("offline") })

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        assertEquals(EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN the function rejects the App Check token WHEN getting a series THEN it is an App Check rejection`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    series = {
                        respondJson(
                            content = """{"error":"app_check_failed"}""",
                            status = HttpStatusCode.Unauthorized,
                        )
                    },
                    catalog = {
                        respondJson(
                            content = """{"error":"app_check_failed"}""",
                            status = HttpStatusCode.Unauthorized,
                        )
                    },
                ),
            )

            // When
            val result = repository.fetchSeries(BookId.GEN)

            // Then
            assertEquals(EpisodeSeriesResultModel.Failed(EpisodeFailureModel.APP_CHECK_REJECTED), result)
            // Why: the book's own call would be refused the same way, so only the catalog was asked for.
            assertEquals(1, functionRequests().size)
        }

    @Test
    fun `GIVEN a series that failed offline WHEN getting it again online THEN asks for the catalog again`() = runTest {
        // Given
        var isOffline = true
        val online = respondEpisodes()
        prepareScenario(
            respond = { request ->
                if (isOffline) throw IOException("offline")
                online(request)
            },
        )
        repository.fetchSeries(BookId.GEN)
        isOffline = false

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        assertIs<EpisodeSeriesResultModel.Success>(result)
        assertEquals(
            listOf(
                """{"action":"catalog"}""",
                """{"action":"catalog"}""",
            ),
            functionRequests().map(RecordedRequest::body),
        )
    }

    @Test
    fun `GIVEN an App Check token WHEN calling the function THEN sends it in its header`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(),
            appCheckToken = "app-check-token",
        )

        // When
        repository.fetchSeries(BookId.GEN)

        // Then
        assertEquals("app-check-token", functionRequests().single().appCheck)
    }

    @Test
    fun `GIVEN no App Check token WHEN calling the function THEN sends no App Check header`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(),
            appCheckToken = null,
        )

        // When
        repository.fetchSeries(BookId.GEN)

        // Then
        assertNull(functionRequests().single().appCheck)
    }

    @Test
    fun `GIVEN an episode WHEN getting its media THEN asks for a grant and downloads the timeline with it`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())

        // When
        val result = repository.fetchEpisodeMedia(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertIs<EpisodeMediaResultModel.Success>(result)
        assertEquals(
            """{"action":"episode","book":"genesis","episode":1,"language":"pt-BR"}""",
            functionRequests().single().body,
        )
        assertEquals(
            listOf("$BASE_URL/pt-BR/timeline.json?grant=tok"),
            workerRequests().map(RecordedRequest::url),
        )
    }

    @Test
    fun `GIVEN a timeline without a media block WHEN getting the media THEN uses the default audio and images`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())

            // When
            val result = repository.fetchEpisodeMedia(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // Then
            val media = assertIs<EpisodeMediaResultModel.Success>(result).media
            assertEquals("$BASE_URL/pt-BR/audio.m4a?grant=tok", media.audioUrl)
            assertNull(media.subtitlesUrl)
            assertNull(media.thumbnail)
            assertEquals(
                "$BASE_URL/images/lamp.webp?grant=tok",
                media.timeline.scenes
                    .first()
                    .imageUrl,
            )
            assertEquals(29, media.timeline.lines.size)
            assertEquals(8, media.timeline.elements.size)
        }

    @Test
    fun `GIVEN a timeline with a media block WHEN getting the media THEN resolves its files from it`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                timeline = genesisTimeline().replaceFirst(
                    "{",
                    """{"media": {"audio": "episode.mp3", "subtitles": "captions.vtt", """ +
                        """"thumbnail": "thumb.jpg", "images": "../../shared/", "imageFormat": "jpg"},""",
                ),
            ),
        )

        // When
        val result = repository.fetchEpisodeMedia(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        val media = assertIs<EpisodeMediaResultModel.Success>(result).media
        assertEquals("$BASE_URL/pt-BR/episode.mp3?grant=tok", media.audioUrl)
        assertEquals("$BASE_URL/pt-BR/captions.vtt?grant=tok", media.subtitlesUrl)
        assertEquals(
            EpisodeImageModel(
                url = "$BASE_URL/pt-BR/thumb.jpg?grant=tok",
                cacheKey = "$BASE_URL/pt-BR/thumb.jpg",
            ),
            media.thumbnail,
        )
        assertEquals(
            "https://media.test/podcasts/genesis/01/shared/lamp.jpg?grant=tok",
            media.timeline.scenes
                .first()
                .imageUrl,
        )
    }

    @Test
    fun `GIVEN a media block naming only some files WHEN getting the media THEN uses the defaults for the rest`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    timeline = genesisTimeline().replaceFirst(
                        "{",
                        """{"media": {"subtitles": "captions.vtt"},""",
                    ),
                ),
            )

            // When
            val result = repository.fetchEpisodeMedia(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // Then
            val media = assertIs<EpisodeMediaResultModel.Success>(result).media
            assertEquals("$BASE_URL/pt-BR/audio.m4a?grant=tok", media.audioUrl)
            assertEquals("$BASE_URL/pt-BR/captions.vtt?grant=tok", media.subtitlesUrl)
            assertEquals(
                "$BASE_URL/images/lamp.webp?grant=tok",
                media.timeline.scenes
                    .first()
                    .imageUrl,
            )
        }

    @Test
    fun `GIVEN a grant with reserved characters WHEN getting the media THEN every URL carries it encoded`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes(grant = "a+b/c="))

        // When
        val result = repository.fetchEpisodeMedia(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        val media = assertIs<EpisodeMediaResultModel.Success>(result).media
        val urls = listOf(media.audioUrl) + media.timeline.scenes.map { scene -> scene.imageUrl }
        assertTrue(urls.all { url -> url.endsWith("?grant=a%2Bb%2Fc%3D") }, urls.toString())
        assertEquals(
            "$BASE_URL/pt-BR/timeline.json?grant=a%2Bb%2Fc%3D",
            workerRequests().single().url,
        )
    }

    @Test
    fun `GIVEN a grant with more than 10 minutes left WHEN getting the same media again THEN reuses the grant`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            getGenesisMedia(Language.PORTUGUESE_BRAZIL)
            advanceClock(49.minutes)

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertIs<EpisodeMediaResultModel.Success>(result)
            assertEquals(1, functionRequests().size)
            assertEquals(2, workerRequests().size)
        }

    @Test
    fun `GIVEN a grant another account got WHEN a different user gets the same media THEN asks for a new grant`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            userId = "pro-user"
            getGenesisMedia(Language.PORTUGUESE_BRAZIL)
            userId = null

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertIs<EpisodeMediaResultModel.Success>(result)
            assertEquals(2, functionRequests().size)
        }

    @Test
    fun `GIVEN a grant with less than 10 minutes left WHEN getting the same media again THEN asks for a new grant`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            getGenesisMedia(Language.PORTUGUESE_BRAZIL)
            advanceClock(51.minutes)

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertIs<EpisodeMediaResultModel.Success>(result)
            assertEquals(2, functionRequests().size)
        }

    @Test
    fun `GIVEN a grant for one language WHEN getting the media in another language THEN asks for a grant for it`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // When
            getGenesisMedia(Language.ENGLISH)

            // Then
            assertEquals(
                """{"action":"episode","book":"genesis","episode":1,"language":"en"}""",
                functionRequests().last().body,
            )
            assertEquals("$BASE_URL/en/timeline.json?grant=tok", workerRequests().last().url)
        }

    @Test
    fun `GIVEN the Worker refuses the grant once WHEN getting the media THEN asks for a new grant and succeeds`() =
        runTest {
            // Given
            var refusals = 1
            prepareScenario(
                respond = respondEpisodes(
                    worker = {
                        if (refusals-- > 0) {
                            respond(
                                content = "",
                                status = HttpStatusCode.Unauthorized,
                            )
                        } else {
                            respondJson(genesisTimeline())
                        }
                    },
                ),
            )

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertIs<EpisodeMediaResultModel.Success>(result)
            assertEquals(2, functionRequests().size)
            assertEquals(2, workerRequests().size)
        }

    @Test
    fun `GIVEN the Worker always refuses the grant WHEN getting the media THEN renews it only once and fails`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    worker = {
                        respond(
                            content = "",
                            status = HttpStatusCode.Forbidden,
                        )
                    },
                ),
            )

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.UNAVAILABLE), result)
            assertEquals(2, functionRequests().size)
            assertEquals(2, workerRequests().size)
        }

    @Test
    fun `GIVEN the Worker lacks the timeline WHEN getting the media THEN fails as not found without a new grant`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    worker = {
                        respond(
                            content = "",
                            status = HttpStatusCode.NotFound,
                        )
                    },
                ),
            )

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.NOT_FOUND), result)
            assertEquals(1, functionRequests().size)
        }

    @Test
    fun `GIVEN a signed out user WHEN getting a Pro episode THEN fails asking for a login`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                access = {
                    respondJson(
                        content = """{"error":"login_required"}""",
                        status = HttpStatusCode.Unauthorized,
                    )
                },
            ),
        )

        // When
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.LOGIN_REQUIRED), result)
        assertTrue(workerRequests().isEmpty())
    }

    @Test
    fun `GIVEN a free user WHEN getting a Pro episode THEN fails asking for Pro`() = runTest {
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
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.PRO_REQUIRED), result)
    }

    @Test
    fun `GIVEN no connection WHEN getting the media THEN fails asking for a connection`() = runTest {
        // Given
        prepareScenario(respond = { throw IOException("offline") })

        // When
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN a grant and no connection to the Worker WHEN getting the media THEN fails asking for a connection`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes(worker = { throw IOException("offline") }))

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
        }

    @Test
    fun `GIVEN a grant WHEN getting the media THEN tells when its URLs expire`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())

        // When
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        val media = assertIs<EpisodeMediaResultModel.Success>(result).media
        assertEquals(Instant.parse("2026-12-07T11:00:00Z").toEpochMilliseconds(), media.expiresAtEpochMillis)
    }

    @Test
    fun `GIVEN a listed drawing WHEN getting the media THEN its thumbnail is the drawing at its public address`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.fetchCatalog()

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(drawing, assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail)
        }

    @Test
    fun `GIVEN a listed episode with no drawing WHEN getting the media THEN its thumbnail is the painted one listed`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.fetchSeries(BookId.GEN)

            // When
            val result = repository.fetchEpisodeMedia(
                bookId = BookId.GEN,
                episode = 0,
                language = Language.ENGLISH,
            )

            // Then
            assertEquals(
                EpisodeImageModel(
                    url = "$MEDIA_ORIGIN/podcasts/genesis/00/v1/en/thumbnail.webp",
                    cacheKey = "$MEDIA_ORIGIN/podcasts/genesis/00/v1/en/thumbnail.webp",
                ),
                assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail,
            )
        }

    @Test
    fun `GIVEN a listed drawing and a timeline without a thumbnail WHEN getting the media THEN shows the drawing`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes(timeline = genesisTimeline()))
            repository.fetchCatalog()

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(drawing, assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail)
        }

    @Test
    fun `GIVEN a drawing listed over 5 minutes ago WHEN getting the media THEN shows it without asking for the plan`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.fetchCatalog()
            advanceClock(6.minutes)

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(drawing, assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail)
            assertEquals(
                listOf(
                    """{"action":"catalog"}""",
                    """{"action":"episode","book":"genesis","episode":1,"language":"pt-BR"}""",
                ),
                functionRequests().map(RecordedRequest::body),
            )
        }

    @Test
    fun `GIVEN a drawing read from the saved plan WHEN getting the media THEN its thumbnail is that drawing`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.fetchCatalog()
            prepareScenario(respond = respondDrawnEpisodes())
            val saved = repository.findSavedSeriesOrNull(BookId.GEN)

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            val savedUrls = thumbnailUrls(assertIs<EpisodeSeriesResultModel.Success>(saved).series)
            assertEquals(drawing.url, savedUrls[1]?.get(Language.PORTUGUESE_BRAZIL))
            assertEquals(drawing, assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail)
        }

    @Test
    fun `GIVEN a series not read yet WHEN getting the media THEN shows the timeline thumbnail and asks for no plan`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(
                timelineThumbnail(languageTag = "pt-BR"),
                assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail,
            )
            assertEquals(
                listOf("""{"action":"episode","book":"genesis","episode":1,"language":"pt-BR"}"""),
                functionRequests().map(RecordedRequest::body),
            )
        }

    @Test
    fun `GIVEN a plan still on its way WHEN getting the media THEN answers before it arrives`() = runTest {
        // Given
        val reachedCatalog = CompletableDeferred<Unit>()
        val catalogGate = CompletableDeferred<Unit>()
        val episodes = respondDrawnEpisodes()
        prepareScenario(
            respond = { request ->
                if (request.body.toByteArray().decodeToString() == """{"action":"catalog"}""") {
                    reachedCatalog.complete(Unit)
                    catalogGate.await()
                }
                episodes(request)
            },
        )
        val catalog = async { repository.fetchCatalog() }
        reachedCatalog.await()

        // When
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(
            timelineThumbnail(languageTag = "pt-BR"),
            assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail,
        )
        // Had the media waited, virtual time would have run out the timeout of the plan's request.
        catalogGate.complete(Unit)
        assertIs<EpisodeCatalogResultModel.Success>(catalog.await())
    }

    @Test
    fun `GIVEN a drawing listed with no known origin WHEN getting the media THEN shows the timeline thumbnail`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    catalog = { respondJson(withDrawing(catalogResponse("genesis"))) },
                    timeline = timelineWithThumbnail(),
                ),
            )
            repository.fetchCatalog()

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(
                timelineThumbnail(languageTag = "pt-BR"),
                assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail,
            )
        }

    @Test
    fun `GIVEN an episode missing from the listed series WHEN getting its media THEN shows the timeline thumbnail`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.fetchCatalog()

            // When
            val result = repository.fetchEpisodeMedia(
                bookId = BookId.GEN,
                episode = 7,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // Then
            assertEquals(
                timelineThumbnail(languageTag = "pt-BR"),
                assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail,
            )
        }

    @Test
    fun `GIVEN a language missing from the listed episode WHEN getting its media THEN shows the timeline thumbnail`() =
        runTest {
            // Given
            prepareScenario(respond = respondDrawnEpisodes())
            repository.fetchCatalog()

            // When
            val result = getGenesisMedia(Language.ENGLISH)

            // Then
            assertEquals(
                timelineThumbnail(languageTag = "en"),
                assertIs<EpisodeMediaResultModel.Success>(result).media.thumbnail,
            )
        }

    @Test
    fun `GIVEN a downloaded episode WHEN getting its media THEN plays the download with no Worker request`() = runTest {
        // Given
        val offlineMedia = offlineMedia()
        prepareScenario(
            respond = respondEpisodes(),
            offlineSource = FakeOfflineSource(
                media = offlineMedia,
                series = null,
                downloadedVersion = null,
            ),
        )

        // When
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(EpisodeMediaResultModel.Success(offlineMedia), result)
        assertTrue(workerRequests().isEmpty())
    }

    @Test
    fun `GIVEN a download of a version the server replaced WHEN getting its media THEN streams the new one`() =
        runTest {
            // Given
            val offlineSource = FakeOfflineSource(
                media = offlineMedia(),
                series = null,
                downloadedVersion = 99,
            )
            prepareScenario(
                respond = respondEpisodes(),
                offlineSource = offlineSource,
            )

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            val media = assertIs<EpisodeMediaResultModel.Success>(result).media
            assertTrue(media.audioUrl.startsWith("https://$MEDIA_HOST/"))
            assertNull(media.audioFilePath)
        }

    @Test
    fun `GIVEN a downloaded Pro episode and Pro lapsed WHEN getting its media THEN answers that Pro is required`() =
        runTest {
            // Given
            userId = "user-1"
            isPro = false
            prepareScenario(
                respond = respondEpisodes(),
                offlineSource = FakeOfflineSource(
                    media = offlineMedia(),
                    series = null,
                    downloadedVersion = null,
                ),
            )

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.PRO_REQUIRED), result)
            assertTrue(workerRequests().isEmpty())
        }

    @Test
    fun `GIVEN a downloaded Pro episode and no account WHEN getting its media THEN answers that a login is required`() =
        runTest {
            // Given
            isPro = false
            prepareScenario(
                respond = respondEpisodes(),
                offlineSource = FakeOfflineSource(
                    media = offlineMedia(),
                    series = null,
                    downloadedVersion = null,
                ),
            )

            // When
            val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(EpisodeMediaResultModel.Failed(EpisodeFailureModel.LOGIN_REQUIRED), result)
        }

    @Test
    fun `GIVEN the free introduction downloaded without Pro WHEN getting its media THEN plays the download`() =
        runTest {
            // Given
            isPro = false
            val offlineMedia = offlineMedia()
            prepareScenario(
                respond = respondEpisodes(),
                offlineSource = FakeOfflineSource(
                    media = offlineMedia,
                    series = null,
                    downloadedVersion = null,
                ),
            )

            // When
            val result = repository.fetchEpisodeMedia(
                bookId = BookId.GEN,
                episode = 0,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // Then
            assertEquals(EpisodeMediaResultModel.Success(offlineMedia), result)
        }

    @Test
    fun `GIVEN a downloaded episode the player cannot read WHEN discarding it THEN drops the download`() = runTest {
        // Given
        val offlineSource = FakeOfflineSource(
            media = offlineMedia(),
            series = null,
            downloadedVersion = null,
        )
        prepareScenario(
            respond = respondEpisodes(),
            offlineSource = offlineSource,
        )

        // When
        repository.discardDownloadedMedia(
            bookId = BookId.GEN,
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(listOf(1), offlineSource.discarded)
    }

    @Test
    fun `GIVEN a disk error WHEN discarding a download THEN does not fail`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(),
            offlineSource = object : EpisodeOfflineSource by NoOfflineSource {
                override suspend fun discardMedia(
                    bookId: BookId,
                    episode: Int,
                    language: Language,
                ): Unit = throw EpisodeStorageException(IOException("broken disk"))
            },
        )

        // When
        val result = runCatching {
            repository.discardDownloadedMedia(
                bookId = BookId.GEN,
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
            )
        }

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN a download that cannot be read WHEN getting its media THEN streams the episode`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(),
            offlineSource = object : EpisodeOfflineSource by NoOfflineSource {
                override suspend fun findMediaOrNull(
                    bookId: BookId,
                    episode: Int,
                    language: Language,
                    fetchPublishedVersion: suspend () -> Int?,
                ): EpisodeMediaModel = throw EpisodeStorageException(IOException("broken disk"))
            },
        )

        // When
        val result = getGenesisMedia(Language.PORTUGUESE_BRAZIL)

        // Then
        val media = assertIs<EpisodeMediaResultModel.Success>(result).media
        assertTrue(media.audioUrl.startsWith("https://$MEDIA_HOST/"))
    }

    @Test
    fun `GIVEN no connection and a stored series WHEN getting the series THEN answers with the stored one`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            offlineSource = FakeOfflineSource(
                media = null,
                series = storedSeries(),
                downloadedVersion = null,
            ),
        )

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        val series = assertIs<EpisodeSeriesResultModel.Success>(result).series
        assertEquals(BookId.GEN, series.bookId)
        assertEquals(16, series.episodeCount)
    }

    @Test
    fun `GIVEN a server error and a stored series WHEN getting the series THEN answers with the stored one`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    series = {
                        respondJson(
                            content = """{"error":"app_check_failed"}""",
                            status = HttpStatusCode.Unauthorized,
                        )
                    },
                    catalog = {
                        respondJson(
                            content = """{"error":"app_check_failed"}""",
                            status = HttpStatusCode.Unauthorized,
                        )
                    },
                ),
                offlineSource = FakeOfflineSource(
                    media = null,
                    series = storedSeries(),
                    downloadedVersion = null,
                ),
            )

            // When
            val result = repository.fetchSeries(BookId.GEN)

            // Then
            assertIs<EpisodeSeriesResultModel.Success>(result)
        }

    @Test
    fun `GIVEN a series answered from the stored copy WHEN getting it again THEN asks the function again`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            offlineSource = FakeOfflineSource(
                media = null,
                series = storedSeries(),
                downloadedVersion = null,
            ),
        )
        repository.fetchSeries(BookId.GEN)

        // When
        repository.fetchSeries(BookId.GEN)

        // Then
        assertEquals(
            listOf(
                """{"action":"catalog"}""",
                """{"action":"catalog"}""",
            ),
            functionRequests().map(RecordedRequest::body),
        )
    }

    @Test
    fun `GIVEN a book without a published series and a stored copy WHEN getting it THEN it is not published`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    series = {
                        respondJson(
                            content = """{"error":"not_found"}""",
                            status = HttpStatusCode.NotFound,
                        )
                    },
                    catalog = { respondJson(catalogResponse()) },
                ),
                offlineSource = FakeOfflineSource(
                    media = null,
                    series = storedSeries(),
                    downloadedVersion = null,
                ),
            )

            // When
            val result = repository.fetchSeries(BookId.GEN)

            // Then
            assertEquals(EpisodeSeriesResultModel.NotPublished, result)
        }

    @Test
    fun `GIVEN no connection and a stored series that cannot be read WHEN getting the series THEN fails`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            offlineSource = object : EpisodeOfflineSource by NoOfflineSource {
                override suspend fun findSeriesOrNull(bookSlug: String): SeriesDto? = error("broken disk")
            },
        )

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        assertEquals(EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN published series WHEN getting the catalog THEN asks the function for the catalog`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())

        // When
        repository.fetchCatalog()

        // Then
        val request = functionRequests().single()
        assertEquals("/functions/v1/get-episode-access", request.path)
        assertEquals("""{"action":"catalog"}""", request.body)
    }

    @Test
    fun `GIVEN an App Check token WHEN getting the catalog THEN sends it in its header`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(),
            appCheckToken = "app-check-token",
        )

        // When
        repository.fetchCatalog()

        // Then
        assertEquals("app-check-token", functionRequests().single().appCheck)
    }

    @Test
    fun `GIVEN a catalog out of Bible order WHEN getting it THEN maps each series in canonical order`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                catalog = {
                    respondJson(
                        catalogResponse(
                            "john",
                            "genesis",
                            "exodus",
                        ),
                    )
                },
            ),
        )

        // When
        val result = repository.fetchCatalog()

        // Then
        val series = assertIs<EpisodeCatalogResultModel.Success>(result).series
        assertEquals(
            listOf(
                BookId.GEN,
                BookId.EXO,
                BookId.JHN,
            ),
            series.map(EpisodeSeriesModel::bookId),
        )
        assertEquals(16, series.first().episodeCount)
    }

    @Test
    fun `GIVEN a catalog with a book slug the app does not know WHEN getting it THEN skips that series`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                catalog = {
                    respondJson(
                        catalogResponse(
                            "genesis",
                            "tobit",
                        ),
                    )
                },
            ),
        )

        // When
        val result = repository.fetchCatalog()

        // Then
        val series = assertIs<EpisodeCatalogResultModel.Success>(result).series
        assertEquals(listOf(BookId.GEN), series.map(EpisodeSeriesModel::bookId))
    }

    @Test
    fun `GIVEN a catalog fetched WHEN getting a published series THEN answers it from memory`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        advanceClock(5.minutes - 1.seconds)

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        val series = assertIs<EpisodeSeriesResultModel.Success>(result).series
        assertEquals(BookId.GEN, series.bookId)
        assertEquals(16, series.episodeCount)
        assertEquals(1, functionRequests().size)
    }

    @Test
    fun `GIVEN a catalog fetched WHEN getting a book missing from it THEN it is not published without asking`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            repository.fetchCatalog()

            // When
            val result = repository.fetchSeries(BookId.EXO)

            // Then
            assertEquals(EpisodeSeriesResultModel.NotPublished, result)
            assertEquals(1, functionRequests().size)
        }

    @Test
    fun `GIVEN a catalog fetched 5 minutes ago WHEN getting a series THEN asks for the catalog again`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        advanceClock(5.minutes)

        // When
        repository.fetchSeries(BookId.GEN)

        // Then
        assertEquals(
            listOf(
                """{"action":"catalog"}""",
                """{"action":"catalog"}""",
            ),
            functionRequests().map(RecordedRequest::body),
        )
    }

    @Test
    fun `GIVEN a catalog fetched less than 5 minutes ago WHEN getting it again THEN answers from memory`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        val first = repository.fetchCatalog()
        advanceClock(5.minutes - 1.seconds)

        // When
        val result = repository.fetchCatalog()

        // Then
        assertEquals(first, result)
        assertEquals(1, functionRequests().size)
    }

    @Test
    fun `GIVEN a catalog fetched 5 minutes ago WHEN getting it again THEN asks the function again`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        advanceClock(5.minutes)

        // When
        val result = repository.fetchCatalog()

        // Then
        assertIs<EpisodeCatalogResultModel.Success>(result)
        assertEquals(2, functionRequests().size)
    }

    @Test
    fun `GIVEN an empty catalog WHEN getting it THEN succeeds with no series`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes(catalog = { respondJson(catalogResponse()) }))

        // When
        val result = repository.fetchCatalog()

        // Then
        assertEquals(EpisodeCatalogResultModel.Success(emptyList()), result)
    }

    @Test
    fun `GIVEN an empty catalog fetched WHEN getting any series THEN it is not published without asking`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes(catalog = { respondJson(catalogResponse()) }))
        repository.fetchCatalog()

        // When
        val results = listOf(
            BookId.GEN,
            BookId.PSA,
            BookId.REV,
        ).map { bookId -> repository.fetchSeries(bookId) }

        // Then
        assertTrue(results.all { result -> result == EpisodeSeriesResultModel.NotPublished }, results.toString())
        assertEquals(1, functionRequests().size)
    }

    @Test
    fun `GIVEN no connection and a downloaded series WHEN getting the published series THEN fails`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            offlineSource = genesisOfflineSource(),
        )

        // When
        val result = repository.fetchPublishedSeries(BookId.GEN)

        // Then
        assertEquals(EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION), result)
    }

    @Test
    fun `GIVEN no connection and a downloaded series WHEN getting the catalog THEN fails with the downloaded series`() =
        runTest {
            // Given
            prepareScenario(
                respond = { throw IOException("offline") },
                offlineSource = genesisOfflineSource(),
            )

            // When
            val result = repository.fetchCatalog()

            // Then
            val failed = assertIs<EpisodeCatalogResultModel.Failed>(result)
            assertEquals(EpisodeFailureModel.NO_CONNECTION, failed.failure)
            assertEquals(listOf(BookId.GEN), failed.offlineSeries.map(EpisodeSeriesModel::bookId))
            assertEquals(16, failed.offlineSeries.single().episodeCount)
        }

    @Test
    fun `GIVEN a server error and a downloaded series WHEN getting the catalog THEN fails as unavailable`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                catalog = {
                    respondJson(
                        content = """{"error":"internal"}""",
                        status = HttpStatusCode.InternalServerError,
                    )
                },
            ),
            offlineSource = genesisOfflineSource(),
        )

        // When
        val result = repository.fetchCatalog()

        // Then
        val failed = assertIs<EpisodeCatalogResultModel.Failed>(result)
        assertEquals(EpisodeFailureModel.UNAVAILABLE, failed.failure)
        assertEquals(listOf(BookId.GEN), failed.offlineSeries.map(EpisodeSeriesModel::bookId))
    }

    @Test
    fun `GIVEN no connection and no downloads WHEN getting the catalog THEN fails with no offline series`() = runTest {
        // Given
        prepareScenario(respond = { throw IOException("offline") })

        // When
        val result = repository.fetchCatalog()

        // Then
        assertEquals(
            EpisodeCatalogResultModel.Failed(
                failure = EpisodeFailureModel.NO_CONNECTION,
                offlineSeries = emptyList(),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a catalog that failed offline WHEN getting it again online THEN asks the function again`() = runTest {
        // Given
        var isOffline = true
        val online = respondEpisodes()
        prepareScenario(
            respond = { request ->
                if (isOffline) throw IOException("offline")
                online(request)
            },
        )
        repository.fetchCatalog()
        isOffline = false

        // When
        val result = repository.fetchCatalog()

        // Then
        assertIs<EpisodeCatalogResultModel.Success>(result)
        assertEquals(2, functionRequests().size)
    }

    @Test
    fun `GIVEN a downloaded series that cannot be read WHEN the catalog fails THEN leaves out only that series`() =
        runTest {
            // Given
            prepareScenario(
                respond = { throw IOException("offline") },
                offlineSource = object : EpisodeOfflineSource by NoOfflineSource {
                    override suspend fun findSeriesOrNull(bookSlug: String): SeriesDto? = when (bookSlug) {
                        "genesis" -> storedSeries()
                        "exodus" -> throw EpisodeStorageException(IOException("broken disk"))
                        else -> null
                    }
                },
            )

            // When
            val result = repository.fetchCatalog()

            // Then
            val failed = assertIs<EpisodeCatalogResultModel.Failed>(result)
            assertEquals(listOf(BookId.GEN), failed.offlineSeries.map(EpisodeSeriesModel::bookId))
        }

    @Test
    fun `GIVEN a catalog naming the media origin WHEN getting it THEN each episode language has its thumbnail there`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    catalog = { respondJson(withMediaBaseUrl(catalogResponse("genesis"))) },
                ),
            )

            // When
            val result = repository.fetchCatalog()

            // Then
            val series = assertIs<EpisodeCatalogResultModel.Success>(result).series.single()
            assertEquals(genesisThumbnailUrls(), thumbnailUrls(series))
        }

    @Test
    fun `GIVEN a catalog naming the media origin WHEN getting a series THEN its episodes have thumbnails there`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    catalog = { respondJson(withMediaBaseUrl(catalogResponse("genesis"))) },
                ),
            )

            // When
            val result = repository.fetchSeries(BookId.GEN)

            // Then
            val series = assertIs<EpisodeSeriesResultModel.Success>(result).series
            assertEquals(genesisThumbnailUrls(), thumbnailUrls(series))
        }

    @Test
    fun `GIVEN the catalog fails and the series names the origin WHEN getting a series THEN it has thumbnails there`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    catalog = {
                        respondJson(
                            content = """{"error":"internal"}""",
                            status = HttpStatusCode.InternalServerError,
                        )
                    },
                    series = {
                        respondJson(withMediaBaseUrl("""{"series": ${readFixture("genesis-series.json")}}"""))
                    },
                ),
            )

            // When
            val result = repository.fetchSeries(BookId.GEN)

            // Then
            val series = assertIs<EpisodeSeriesResultModel.Success>(result).series
            assertEquals(genesisThumbnailUrls(), thumbnailUrls(series))
        }

    @Test
    fun `GIVEN an older backend after a catalog naming the origin WHEN getting it again THEN keeps thumbnails`() =
        runTest {
            // Given
            var catalogCalls = 0
            prepareScenario(
                respond = respondEpisodes(
                    catalog = {
                        catalogCalls++
                        val response = catalogResponse("genesis")
                        respondJson(if (catalogCalls == 1) withMediaBaseUrl(response) else response)
                    },
                ),
            )
            repository.fetchCatalog()
            advanceClock(5.minutes)

            // When
            val result = repository.fetchCatalog()

            // Then
            val series = assertIs<EpisodeCatalogResultModel.Success>(result).series.single()
            assertEquals(genesisThumbnailUrls(), thumbnailUrls(series))
            assertEquals(2, catalogCalls)
        }

    @Test
    fun `GIVEN no connection yet and a stored series WHEN getting it THEN its episodes have no thumbnails`() = runTest {
        // Given
        prepareScenario(
            respond = { throw IOException("offline") },
            offlineSource = FakeOfflineSource(
                media = null,
                series = storedSeries(),
                downloadedVersion = null,
            ),
        )

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        val series = assertIs<EpisodeSeriesResultModel.Success>(result).series
        assertEquals(
            genesisThumbnailUrls().mapValues { (_, languages) -> languages.mapValues { null } },
            thumbnailUrls(series),
        )
    }

    @Test
    fun `GIVEN a catalog fetched in an earlier session WHEN finding a saved series THEN answers it without asking`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            val fetched = repository.fetchSeries(BookId.GEN)
            prepareScenario(respond = respondEpisodes())

            // When
            val saved = repository.findSavedSeriesOrNull(BookId.GEN)

            // Then
            assertIs<EpisodeSeriesResultModel.Success>(saved)
            assertEquals(fetched, saved)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `GIVEN a saved catalog without the book WHEN finding its saved series THEN it is not published`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = respondEpisodes())

        // When
        val saved = repository.findSavedSeriesOrNull(BookId.EXO)

        // Then
        assertEquals(EpisodeSeriesResultModel.NotPublished, saved)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `GIVEN nothing ever saved WHEN finding a saved series THEN answers null without asking`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())

        // When
        val saved = repository.findSavedSeriesOrNull(BookId.GEN)

        // Then
        assertNull(saved)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `GIVEN a saved catalog naming a book in another case WHEN finding its saved series THEN answers it`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes(catalog = { respondJson(catalogResponse("Genesis")) }))
            repository.fetchCatalog()
            prepareScenario(respond = respondEpisodes())

            // When
            val saved = repository.findSavedSeriesOrNull(BookId.GEN)

            // Then
            assertEquals(BookId.GEN, assertIs<EpisodeSeriesResultModel.Success>(saved).series.bookId)
        }

    @Test
    fun `GIVEN only one book fetched on its own WHEN finding a saved series in a new session THEN answers null`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes(catalog = { respondServerError() }))
            assertIs<EpisodeSeriesResultModel.Success>(repository.fetchSeries(BookId.GEN))
            prepareScenario(respond = respondEpisodes())

            // When
            val saved = repository.findSavedSeriesOrNull(BookId.GEN)

            // Then
            assertNull(saved)
        }

    @Test
    fun `GIVEN a saved catalog WHEN a new one is fetched THEN it replaces the saved one`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = respondEpisodes(catalog = { respondJson(catalogResponse("exodus")) }))
        val updatingRepository = repository
        prepareScenario(respond = respondEpisodes())

        // When
        updatingRepository.fetchCatalog()

        // Then
        assertEquals(EpisodeSeriesResultModel.NotPublished, repository.findSavedSeriesOrNull(BookId.GEN))
        assertIs<EpisodeSeriesResultModel.Success>(repository.findSavedSeriesOrNull(BookId.EXO))
    }

    @Test
    fun `GIVEN a saved catalog and no connection WHEN fetching the catalog THEN the saved one stays`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = { throw IOException("offline") })

        // When
        val result = repository.fetchCatalog()

        // Then
        assertIs<EpisodeCatalogResultModel.Failed>(result)
        assertIs<EpisodeSeriesResultModel.Success>(repository.findSavedSeriesOrNull(BookId.GEN))
    }

    @Test
    fun `GIVEN a saved catalog and a server error WHEN fetching the catalog THEN the saved one stays`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = respondEpisodes(catalog = { respondServerError() }))

        // When
        val result = repository.fetchCatalog()

        // Then
        assertIs<EpisodeCatalogResultModel.Failed>(result)
        assertIs<EpisodeSeriesResultModel.Success>(repository.findSavedSeriesOrNull(BookId.GEN))
    }

    @Test
    fun `GIVEN a saved catalog naming the media origin WHEN finding a series in a new session THEN has its pictures`() =
        runTest {
            // Given
            prepareScenario(
                respond = respondEpisodes(
                    catalog = { respondJson(withMediaBaseUrl(withCover(catalogResponse("genesis")))) },
                ),
            )
            repository.fetchCatalog()
            prepareScenario(respond = respondEpisodes())

            // When
            val saved = repository.findSavedSeriesOrNull(BookId.GEN)

            // Then
            val series = assertIs<EpisodeSeriesResultModel.Success>(saved).series
            assertEquals("$MEDIA_ORIGIN/podcasts/genesis/00/v1/cover.webp", series.coverUrl)
            assertEquals(genesisThumbnailUrls(), thumbnailUrls(series))
        }

    @Test
    fun `GIVEN a newer origin learned in this session WHEN finding a saved series THEN its cover is there`() = runTest {
        // Given
        prepareScenario(
            respond = respondEpisodes(
                catalog = {
                    respondJson(
                        withMediaBaseUrl(
                            response = withCover(catalogResponse("genesis")),
                            origin = "https://old-media.bibleplanner.app",
                        ),
                    )
                },
            ),
        )
        repository.fetchCatalog()
        prepareScenario(
            respond = respondEpisodes(
                catalog = { respondServerError() },
                series = {
                    respondJson(withMediaBaseUrl("""{"series": ${readFixture("genesis-series.json")}}"""))
                },
            ),
        )
        repository.fetchSeries(BookId.EXO)

        // When
        val saved = repository.findSavedSeriesOrNull(BookId.GEN)

        // Then
        val series = assertIs<EpisodeSeriesResultModel.Success>(saved).series
        assertEquals("$MEDIA_ORIGIN/podcasts/genesis/00/v1/cover.webp", series.coverUrl)
    }

    @Test
    fun `GIVEN a saved series already read WHEN getting the series THEN still asks the function`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = respondEpisodes(catalog = { respondJson(catalogResponse()) }))
        repository.findSavedSeriesOrNull(BookId.GEN)

        // When
        val result = repository.fetchSeries(BookId.GEN)

        // Then
        assertEquals(EpisodeSeriesResultModel.NotPublished, result)
        assertEquals(listOf("""{"action":"catalog"}"""), functionRequests().map(RecordedRequest::body))
    }

    @Test
    fun `GIVEN a saved series already read WHEN getting the catalog THEN still asks the function`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = respondEpisodes(catalog = { respondJson(catalogResponse("exodus")) }))
        repository.findSavedSeriesOrNull(BookId.GEN)

        // When
        val result = repository.fetchCatalog()

        // Then
        val series = assertIs<EpisodeCatalogResultModel.Success>(result).series
        assertEquals(listOf(BookId.EXO), series.map(EpisodeSeriesModel::bookId))
        assertEquals(1, functionRequests().size)
    }

    @Test
    fun `GIVEN a data store that fails to read WHEN finding a saved series THEN answers null`() = runTest {
        // Given
        prepareScenario(respond = respondEpisodes())
        repository.fetchCatalog()
        prepareScenario(respond = respondEpisodes())
        catalogDataStore.readError = IOException("broken disk")

        // When
        val saved = repository.findSavedSeriesOrNull(BookId.GEN)

        // Then
        assertNull(saved)
    }

    @Test
    fun `GIVEN a data store that fails to write WHEN fetching the catalog THEN succeeds and is known this session`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            catalogDataStore.writeError = IOException("full disk")

            // When
            val result = repository.fetchCatalog()

            // Then
            val series = assertIs<EpisodeCatalogResultModel.Success>(result).series
            assertEquals(listOf(BookId.GEN), series.map(EpisodeSeriesModel::bookId))
            assertEquals(
                EpisodeSeriesResultModel.Success(series.single()),
                repository.findSavedSeriesOrNull(BookId.GEN),
            )
        }

    @Test
    fun `GIVEN a write that never ends WHEN fetching the catalog THEN answers it and its series are available`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            catalogDataStore.writeGate = CompletableDeferred()

            // When
            val result = repository.fetchCatalog()

            // Then
            val series = assertIs<EpisodeCatalogResultModel.Success>(result).series
            assertEquals(listOf(BookId.GEN), series.map(EpisodeSeriesModel::bookId))
            assertEquals(EpisodeSeriesResultModel.Success(series.single()), repository.fetchSeries(BookId.GEN))
            assertEquals(1, functionRequests().size)
            assertEquals(1, catalogDataStore.writeAttempts)
        }

    @Test
    fun `GIVEN a caller cancelled after its answer WHEN the slow write ends THEN a new session finds the catalog`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            val writeGate = CompletableDeferred<Unit>()
            catalogDataStore.writeGate = writeGate
            val fetchingRepository = repository
            val answered = CompletableDeferred<Unit>()
            val caller = launch {
                fetchingRepository.fetchCatalog()
                answered.complete(Unit)
                awaitCancellation()
            }
            answered.await()
            caller.cancelAndJoin()
            prepareScenario(respond = respondEpisodes())

            // When
            writeGate.complete(Unit)

            // Then
            assertIs<EpisodeSeriesResultModel.Success>(repository.findSavedSeriesOrNull(BookId.GEN))
            assertTrue(requests.isEmpty())
        }

    @Test
    fun `GIVEN a catalog that could not be saved WHEN the same one is fetched again THEN a new session finds it`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            catalogDataStore.writeError = IOException("full disk")
            repository.fetchCatalog()
            catalogDataStore.writeError = null
            advanceClock(5.minutes)
            val fetchingRepository = repository
            prepareScenario(respond = respondEpisodes())

            // When
            fetchingRepository.fetchCatalog()

            // Then
            assertIs<EpisodeSeriesResultModel.Success>(repository.findSavedSeriesOrNull(BookId.GEN))
        }

    @Test
    fun `GIVEN a catalog fetched 5 minutes ago WHEN the same one is fetched again THEN does not write it again`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            repository.fetchCatalog()
            advanceClock(5.minutes)

            // When
            repository.fetchCatalog()

            // Then
            assertEquals(2, functionRequests().size)
            assertEquals(1, catalogDataStore.writeAttempts)
        }

    @Test
    fun `GIVEN a saved catalog WHEN finding the saved series of several books THEN reads the data store once`() =
        runTest {
            // Given
            prepareScenario(respond = respondEpisodes())
            repository.fetchCatalog()
            prepareScenario(respond = { throw IOException("offline") })

            // When
            val genesis = repository.findSavedSeriesOrNull(BookId.GEN)
            val exodus = repository.findSavedSeriesOrNull(BookId.EXO)

            // Then
            assertIs<EpisodeSeriesResultModel.Success>(genesis)
            assertEquals(EpisodeSeriesResultModel.NotPublished, exodus)
            assertEquals(1, catalogDataStore.readAttempts)
        }

    private fun withMediaBaseUrl(
        response: String,
        origin: String = MEDIA_ORIGIN,
    ): String = response.replaceFirst("{", """{"media_base_url": "$origin/", """)

    private fun withCover(response: String): String =
        response.replaceFirst(""""episodeCount"""", """"cover": "00/v1/cover.webp", "episodeCount"""")

    // Episode 1 gets its drawing, which sits in another version's folder than its files; episode 0 has none.
    private fun withDrawing(response: String): String = response.replaceFirst(
        oldValue = """"path": "01/v1"""",
        newValue = """"path": "01/v1", "thumbnail": "01/v3/cover.webp"""",
    )

    private fun timelineWithThumbnail(): String = genesisTimeline().replaceFirst(
        oldValue = "{",
        newValue = """{"media": {"thumbnail": "thumb.jpg"},""",
    )

    private fun timelineThumbnail(languageTag: String): EpisodeImageModel = EpisodeImageModel(
        url = "$BASE_URL/$languageTag/thumb.jpg?grant=tok",
        cacheKey = "$BASE_URL/$languageTag/thumb.jpg",
    )

    private fun MockRequestHandleScope.respondServerError(): HttpResponseData = respondJson(
        content = """{"error":"internal"}""",
        status = HttpStatusCode.InternalServerError,
    )

    private fun thumbnailUrls(series: EpisodeSeriesModel): Map<Int, Map<Language, String?>> =
        series.episodes.associate { episode ->
            episode.number to episode.languages.mapValues { (_, details) -> details.thumbnailUrl }
        }

    private fun genesisThumbnailUrls(): Map<Int, Map<Language, String?>> = mapOf(
        0 to mapOf(
            Language.PORTUGUESE_BRAZIL to "$MEDIA_ORIGIN/podcasts/genesis/00/v1/pt-BR/thumbnail.webp",
            Language.ENGLISH to "$MEDIA_ORIGIN/podcasts/genesis/00/v1/en/thumbnail.webp",
            Language.SPANISH to "$MEDIA_ORIGIN/podcasts/genesis/00/v1/es/thumbnail.webp",
        ),
        1 to mapOf(
            Language.PORTUGUESE_BRAZIL to "$MEDIA_ORIGIN/podcasts/genesis/01/v1/pt-BR/thumbnail.webp",
        ),
    )

    private fun storedSeries(): SeriesDto =
        json.decodeFromString(SeriesDto.serializer(), readFixture("genesis-series.json"))

    private fun offlineMedia(): EpisodeMediaModel = EpisodeMediaModel(
        timeline = EpisodeTimelineModel(
            title = "Antes de começar",
            speakers = emptyMap(),
            lines = emptyList(),
            cues = emptyList(),
            scenes = emptyList(),
            elements = emptyList(),
            parts = emptyList(),
        ),
        audioUrl = "file:///downloads/podcasts/genesis/01/v1/pt-BR/audio.m4a",
        subtitlesUrl = null,
        thumbnail = null,
        expiresAtEpochMillis = Long.MAX_VALUE,
        audioFilePath = "/downloads/podcasts/genesis/01/v1/pt-BR/audio.m4a",
    )

    private suspend fun getGenesisMedia(language: Language): EpisodeMediaResultModel = repository.fetchEpisodeMedia(
        bookId = BookId.GEN,
        episode = 1,
        language = language,
    )

    private fun advanceClock(duration: Duration) {
        now += duration.inWholeMilliseconds
    }

    private fun functionRequests(): List<RecordedRequest> = requests.filter { request -> request.host == SUPABASE_HOST }

    private fun workerRequests(): List<RecordedRequest> = requests.filter { request -> request.host == MEDIA_HOST }

    private fun respondEpisodes(
        series: MockRequestHandleScope.() -> HttpResponseData = {
            respondJson("""{"series": ${readFixture("genesis-series.json")}}""")
        },
        catalog: MockRequestHandleScope.() -> HttpResponseData = { respondJson(catalogResponse("genesis")) },
        access: MockRequestHandleScope.() -> HttpResponseData = { respondJson(accessResponse(grant = "tok")) },
        grant: String? = null,
        timeline: String = genesisTimeline(),
        worker: MockRequestHandleScope.() -> HttpResponseData = { respondJson(timeline) },
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { request ->
        if (request.url.host == MEDIA_HOST) {
            worker()
        } else {
            val body = request.body.toByteArray().decodeToString()
            val action = json
                .parseToJsonElement(body)
                .jsonObject["action"]
                ?.jsonPrimitive
                ?.content
            when {
                action == "series" -> series()
                action == "catalog" -> catalog()
                grant != null -> respondJson(accessResponse(grant = grant))
                else -> access()
            }
        }
    }

    private fun respondDrawnEpisodes(
        timeline: String = timelineWithThumbnail(),
    ): suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = respondEpisodes(
        catalog = { respondJson(withMediaBaseUrl(withDrawing(catalogResponse("genesis")))) },
        timeline = timeline,
    )

    private fun catalogResponse(vararg bookSlugs: String): String = bookSlugs.joinToString(
        prefix = """{"catalog": [""",
        separator = ",",
        postfix = "]}",
    ) { bookSlug ->
        readFixture("genesis-series.json").replaceFirst(
            """"book": "genesis"""",
            """"book": "$bookSlug"""",
        )
    }

    private fun genesisOfflineSource(): EpisodeOfflineSource = object : EpisodeOfflineSource by NoOfflineSource {
        override suspend fun findSeriesOrNull(bookSlug: String): SeriesDto? =
            storedSeries().takeIf { bookSlug == "genesis" }
    }

    private fun accessResponse(grant: String): String =
        """{"base_url":"$BASE_URL/","grant":"$grant","expires_at":"2026-12-07T11:00:00Z"}"""

    private fun genesisTimeline(): String = readFixture("genesis-00-pt-BR-timeline.json")

    private fun readFixture(name: String): String = requireNotNull(javaClass.getResource("/fixtures/$name")).readText()

    private class RecordedRequest(
        val host: String,
        val path: String,
        val url: String,
        val appCheck: String?,
        val body: String,
    )

    private fun prepareScenario(
        respond: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
        appCheckToken: String? = null,
        offlineSource: EpisodeOfflineSource = NoOfflineSource,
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
                        appCheck = request.headers["X-Firebase-AppCheck"],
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
            appCheckTokenProvider = { appCheckToken },
            freshSessionRunner = FreshSessionRunner(
                auth = client.auth,
                checkRemoteSessionState = { RemoteSessionState.ACTIVE },
                currentTimestampProvider = { now },
            ),
            json = json,
            mediaOrigin = mediaOrigin,
        )
        repository = EpisodesRepositoryImpl(
            remoteDataSource = remoteDataSource,
            seriesFetcher = EpisodeSeriesFetcher(
                remoteDataSource = remoteDataSource,
                currentTimestampProvider = { now },
            ),
            accessRequester = EpisodeAccessRequester(
                remoteDataSource = remoteDataSource,
                bookSlugMapper = bookSlugMapper,
                languageMapper = languageMapper,
            ),
            offlineSource = offlineSource,
            catalogStore = EpisodeCatalogStore(
                dataStore = catalogDataStore,
                json = json,
                mediaOrigin = mediaOrigin,
                dispatcher = Dispatchers.Unconfined,
            ),
            applicationScope = ApplicationScope(CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)),
            currentTimestampProvider = { now },
            getAuthenticatedUserId = { userId },
            observeIsProUser = { flowOf(isPro) },
            bookSlugMapper = bookSlugMapper,
            languageMapper = languageMapper,
            seriesMapper = SeriesMapper(
                languageMapper = languageMapper,
                mediaOrigin = mediaOrigin,
                bookSlugMapper = bookSlugMapper,
            ),
            mediaBuilder = EpisodeMediaBuilder(
                urlBuilder = urlBuilder,
                timelineMapper = TimelineMapper(json),
            ),
            urlBuilder = urlBuilder,
            failureMapper = EpisodeFailureMapper(),
            json = json,
        )
    }

    private companion object {
        const val SUPABASE_HOST = "project.supabase.co"
        const val MEDIA_HOST = "media.test"
        const val MEDIA_ORIGIN = "https://media.bibleplanner.app"
        const val BASE_URL = "https://media.test/podcasts/genesis/01/v1"
    }
}

private class FakeOfflineSource(
    private val media: EpisodeMediaModel?,
    private val series: SeriesDto?,
    private val downloadedVersion: Int?,
) : EpisodeOfflineSource {
    val discarded = mutableListOf<Int>()

    override suspend fun findMediaOrNull(
        bookId: BookId,
        episode: Int,
        language: Language,
        fetchPublishedVersion: suspend () -> Int?,
    ): EpisodeMediaModel? {
        val publishedVersion = media?.let { fetchPublishedVersion() }
        return media.takeIf {
            publishedVersion == null || downloadedVersion == null || publishedVersion == downloadedVersion
        }
    }

    override suspend fun discardMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        discarded += episode
    }

    override suspend fun findSeriesOrNull(bookSlug: String): SeriesDto? = series
}

private object NoOfflineSource : EpisodeOfflineSource {
    override suspend fun findMediaOrNull(
        bookId: BookId,
        episode: Int,
        language: Language,
        fetchPublishedVersion: suspend () -> Int?,
    ): EpisodeMediaModel? = null

    override suspend fun discardMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        // Nothing is downloaded.
    }

    override suspend fun findSeriesOrNull(bookSlug: String): SeriesDto? = null
}
