package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.data.datasource.BibleTextLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleTextRemoteDataSource
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.books.data.repository.BibleTextRepositoryImpl
import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.fake.FakeReadingDatabase
import com.quare.bibleplanner.core.books.fake.RecordingBibleVersionDao
import com.quare.bibleplanner.core.books.fake.ThrowingBucketApi
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity
import com.quare.bibleplanner.core.provider.supabase.testing.StorageServer
import com.quare.bibleplanner.core.utils.locale.Language
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.storage.DownloadOptionBuilder
import io.ktor.client.request.HttpRequestBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class DownloadChapterUseCaseTest {
    private val genesisOne = ChapterRef(
        bibleVersionId = ACF,
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val listedAcf = VersionModel(
        id = ACF,
        name = "Almeida Corrigida Fiel",
        version = "1.0.0",
        language = Language.PORTUGUESE_BRAZIL,
        chapters = 1189,
        size = null,
    )
    private lateinit var useCase: DownloadChapterUseCase
    private lateinit var database: FakeReadingDatabase
    private lateinit var bibleVersionDao: RecordingBibleVersionDao
    private lateinit var server: StorageServer

    @Test
    fun `GIVEN a chapter already stored WHEN downloading it THEN succeeds without a request`() = runTest {
        // Given
        prepareScenario()
        storeText(
            versionId = ACF,
            chapterNumber = 1,
            text = "Stored text",
        )

        // When
        val result = useCase(genesisOne)

        // Then
        assertTrue(result.isSuccess)
        assertTrue(server.requestedPaths.isEmpty())
        assertEquals(
            expected = listOf("Stored text"),
            actual = observedTexts(
                versionId = ACF,
                chapterNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN a missing chapter WHEN downloading it THEN the observed verses show its text`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = useCase(genesisOne)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            expected = listOf("In the beginning", "And the earth was without form"),
            actual = observedTexts(
                versionId = ACF,
                chapterNumber = 1,
            ),
        )
        assertEquals(
            expected = listOf(CHAPTER_ONE_PATH),
            actual = server.requestedPaths,
        )
    }

    @Test
    fun `GIVEN texts of another version and chapter WHEN downloading a chapter THEN leaves them as they are`() =
        runTest {
            // Given
            prepareScenario()
            storeText(
                versionId = KJV,
                chapterNumber = 1,
                text = "Same chapter in another version",
            )
            storeText(
                versionId = ACF,
                chapterNumber = 2,
                text = "Another chapter in the same version",
            )
            val storedTexts = database.verseTexts.toList()

            // When
            val result = useCase(genesisOne)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(
                expected = storedTexts,
                actual = database.verseTexts.take(storedTexts.size),
            )
            assertEquals(
                expected = listOf("In the beginning", "And the earth was without form"),
                actual = observedTexts(
                    versionId = ACF,
                    chapterNumber = 1,
                ),
            )
        }

    @Test
    fun `GIVEN a fresh install WHEN downloading a chapter THEN seeds the books and the version and stores it`() =
        runTest {
            // Given
            prepareScenario(
                areBooksSeeded = false,
                storedVersions = emptyList(),
            )

            // When
            val result = useCase(genesisOne)

            // Then
            assertTrue(result.isSuccess)
            assertEquals(
                expected = listOf(ACF),
                actual = bibleVersionDao.insertedVersions.map { it.id },
            )
            assertEquals(
                expected = listOf("In the beginning", "And the earth was without form"),
                actual = observedTexts(
                    versionId = ACF,
                    chapterNumber = 1,
                ),
            )
        }

    @Test
    fun `GIVEN a version with a download status WHEN downloading a chapter THEN keeps the version as it was`() =
        runTest {
            // Given
            val version = version(
                id = ACF,
                status = DownloadStatus.PAUSED,
            )
            prepareScenario(storedVersions = listOf(version))

            // When
            val result = useCase(genesisOne)

            // Then
            assertTrue(result.isSuccess)
            assertTrue(bibleVersionDao.updatedVersions.isEmpty())
            assertEquals(
                expected = version,
                actual = bibleVersionDao.getVersionById(ACF),
            )
        }

    @Test
    fun `GIVEN a chapter the Bible does not have WHEN downloading it THEN fails without a request`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = useCase(genesisOne.copy(chapterNumber = 51))

        // Then
        assertTrue(result.isFailure)
        assertTrue(server.requestedPaths.isEmpty())
    }

    @Test
    fun `GIVEN an unknown version WHEN downloading a chapter THEN fails and stores nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = useCase(genesisOne.copy(bibleVersionId = "UNKNOWN"))

        // Then
        assertTrue(result.isFailure)
        assertTrue(database.verseTexts.isEmpty())
    }

    @Test
    fun `GIVEN a fresh install offline WHEN downloading a chapter THEN fails with the connection error`() = runTest {
        // Given
        prepareScenario(
            storedVersions = emptyList(),
            listedVersions = Result.failure(
                HttpRequestException(
                    message = "offline",
                    request = HttpRequestBuilder(),
                ),
            ),
        )

        // When
        val result = useCase(genesisOne)

        // Then
        assertIs<HttpRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN two callers after the same chapter WHEN both download it THEN asks for it once and both succeed`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val results = List(2) { async { useCase(genesisOne) } }.awaitAll()

            // Then
            assertTrue(results.all { it.isSuccess })
            assertEquals(
                expected = listOf(CHAPTER_ONE_PATH),
                actual = server.requestedPaths,
            )
        }

    @Test
    fun `GIVEN a file with another chapter WHEN downloading the chapter THEN fails and stores nothing`() = runTest {
        // Given
        prepareScenario(chapterFile = """{"chapter":2,"verses":[{"number":1,"text":"Another chapter"}]}""")

        // When
        val result = useCase(genesisOne)

        // Then
        assertTrue(result.isFailure)
        assertTrue(database.verseTexts.isEmpty())
    }

    @Test
    fun `GIVEN no connection WHEN downloading a missing chapter THEN fails and stores nothing`() = runTest {
        // Given
        prepareScenario(
            downloadError = HttpRequestException(
                message = "offline",
                request = HttpRequestBuilder(),
            ),
        )

        // When
        val result = useCase(genesisOne)

        // Then
        assertIs<HttpRequestException>(result.exceptionOrNull())
        assertTrue(database.verseTexts.isEmpty())
    }

    @Test
    fun `GIVEN a server that keeps failing WHEN downloading a missing chapter THEN fails and stores nothing`() =
        runTest {
            // Given
            prepareScenario(failuresBeforeSuccess = Int.MAX_VALUE)

            // When
            val result = useCase(genesisOne)

            // Then
            assertTrue(result.isFailure)
            assertTrue(database.verseTexts.isEmpty())
        }

    @Test
    fun `GIVEN a file with only unknown verses WHEN downloading the chapter THEN fails and stores nothing`() = runTest {
        // Given
        prepareScenario(chapterFile = """{"chapter":1,"verses":[{"number":99,"text":"Unknown verse"}]}""")

        // When
        val result = useCase(genesisOne)

        // Then
        assertTrue(result.isFailure)
        assertTrue(database.verseTexts.isEmpty())
    }

    @Test
    fun `GIVEN a file that is not a chapter WHEN downloading the chapter THEN fails and stores nothing`() = runTest {
        // Given
        prepareScenario(chapterFile = "<html>Bad gateway</html>")

        // When
        val result = useCase(genesisOne)

        // Then
        assertTrue(result.isFailure)
        assertTrue(database.verseTexts.isEmpty())
    }

    @Test
    fun `GIVEN a cancelled download WHEN downloading a chapter THEN the cancellation propagates`() = runTest {
        // Given
        prepareScenario(downloadError = CancellationException("cancelled"))

        // When
        val thrown = runCatching { useCase(genesisOne) }.exceptionOrNull()

        // Then
        assertIs<CancellationException>(thrown)
    }

    private suspend fun observedTexts(
        versionId: String,
        chapterNumber: Int,
    ): List<String> = GetVersesWithTextsByChapterIdFlowUseCase(database.verseDao)
        .invoke(chapterId(chapterNumber))
        .first()
        .flatMap { it.texts }
        .filter { it.bibleVersionId == versionId }
        .map { it.text }

    private fun storeText(
        versionId: String,
        chapterNumber: Int,
        text: String,
    ) {
        val chapterId = chapterId(chapterNumber)
        database.verseTexts += VerseTextEntity(
            id = 0,
            verseId = database.verses.first { it.chapterId == chapterId }.id,
            bibleVersionId = versionId,
            text = text,
            heading = null,
        )
    }

    private fun chapterId(chapterNumber: Int): Long = database
        .chapter(
            bookId = BookId.GEN,
            chapterNumber = chapterNumber,
        ).id

    private fun version(
        id: String,
        status: DownloadStatus,
    ): BibleVersionEntity = BibleVersionEntity(
        id = id,
        status = status,
        totalChapters = 1189,
        contentVersion = "1.0.0",
    )

    private fun prepareScenario(
        areBooksSeeded: Boolean = true,
        storedVersions: List<BibleVersionEntity> = listOf(ACF, KJV).map { id ->
            version(
                id = id,
                status = DownloadStatus.NOT_STARTED,
            )
        },
        listedVersions: Result<List<VersionModel>> = Result.success(listOf(listedAcf)),
        chapterFile: String = CHAPTER_ONE_JSON,
        failuresBeforeSuccess: Int = 0,
        downloadError: Exception? = null,
    ) {
        bibleVersionDao = RecordingBibleVersionDao(storedVersions)
        database = FakeReadingDatabase().apply {
            isVersionStored = { id -> bibleVersionDao.getVersionById(id) != null }
        }
        if (areBooksSeeded) database.seedGenesis()
        server = StorageServer(
            filesByPath = mapOf(CHAPTER_ONE_PATH to chapterFile),
            failuresBeforeSuccessByPath = mapOf(CHAPTER_ONE_PATH to failuresBeforeSuccess),
        )
        useCase = DownloadChapterUseCase(
            initializeBooksIfNeeded = InitializeBooksIfNeededUseCase(SeedingBooksRepository(database)),
            syncBibleVersions = SyncBibleVersionsUseCase(
                bibleVersionDao = bibleVersionDao,
                verseDao = database.verseDao,
            ),
            bibleVersionRepository = ListedVersionsRepository(listedVersions),
            getChapterId = GetChapterIdUseCase(database.chapterDao),
            bibleVersionDao = bibleVersionDao,
            bibleTextRepository = BibleTextRepositoryImpl(
                localDataSource = BibleTextLocalDataSource(database.verseDao),
                remoteDataSource = BibleTextRemoteDataSource(
                    supabaseBookAbbreviationMapper = SupabaseBookAbbreviationMapper(),
                    bucketApi = downloadError?.let(::FailingBucketApi) ?: server.bucketApi,
                ),
            ),
        )
    }

    private companion object {
        const val ACF = "ACF"
        const val KJV = "KJV"
        const val CHAPTER_ONE_PATH = "bible/ACF/Gn/1.json"
        const val CHAPTER_ONE_JSON =
            """{"chapter":1,"verses":[{"number":1,"text":"In the beginning","heading":"The creation"},""" +
                """{"number":2,"text":"And the earth was without form"}]}"""
    }
}

private fun FakeReadingDatabase.seedGenesis() {
    seedBook(
        bookId = BookId.GEN,
        versesPerChapter = listOf(2, 2),
    )
}

private class SeedingBooksRepository(
    private val database: FakeReadingDatabase,
) : BooksRepository by FakeBooksRepository(books = emptyList()) {
    override suspend fun isDatabaseInitialized(): Boolean = database.books.isNotEmpty()

    override suspend fun initializeDatabase() {
        database.seedGenesis()
    }
}

private class FailingBucketApi(
    private val error: Exception,
) : ThrowingBucketApi() {
    override suspend fun downloadPublic(
        path: String,
        options: DownloadOptionBuilder.() -> Unit,
    ): ByteArray = throw error
}

private class ListedVersionsRepository(
    private val versions: Result<List<VersionModel>>,
) : BibleVersionRepository {
    override suspend fun getVersions(forceRefresh: Boolean): Result<List<VersionModel>> = versions

    override fun observeLastFailure(): Flow<Throwable?> = flowOf(null)

    override fun observeVersions(): Flow<List<VersionModel>> = error("Unexpected call")
}
