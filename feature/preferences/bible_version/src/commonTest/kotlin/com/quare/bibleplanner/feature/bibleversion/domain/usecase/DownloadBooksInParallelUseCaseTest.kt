package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.data.datasource.BibleTextLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleTextRemoteDataSource
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.books.data.repository.BibleTextRepositoryImpl
import com.quare.bibleplanner.core.books.domain.exception.BibleServerUnavailableException
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.supabase.testing.StorageServer
import com.quare.bibleplanner.feature.bibleversion.fake.InMemoryChapterDao
import com.quare.bibleplanner.feature.bibleversion.fake.InMemoryVerseDao
import com.quare.bibleplanner.feature.bibleversion.fake.chaptersOfOtherBooks
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class DownloadBooksInParallelUseCaseTest {
    private lateinit var useCase: DownloadBooksInParallelUseCase
    private lateinit var verseDao: InMemoryVerseDao
    private lateinit var server: StorageServer

    @Test
    fun `GIVEN every book available WHEN downloading the version THEN downloads every book`() = runTest {
        // Given
        prepareScenario(files = mapOf(GENESIS_PATH to CHAPTER_JSON, MATTHEW_PATH to CHAPTER_JSON))

        // When
        val result = useCase(
            versionId = VERSION_ID,
            contentVersion = NO_CONTENT_VERSION,
        )

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            expected = setOf(1L, 2L),
            actual = verseDao.savedVerseTextBatches
                .flatten()
                .map { it.verseId }
                .toSet(),
        )
    }

    @Test
    fun `GIVEN a book that fails to download WHEN downloading the version THEN fails`() = runTest {
        // Given
        prepareScenario(files = mapOf(GENESIS_PATH to CHAPTER_JSON))

        // When
        val result = useCase(
            versionId = VERSION_ID,
            contentVersion = NO_CONTENT_VERSION,
        )

        // Then
        assertEquals(
            expected = "1 chapters of MAT failed to download",
            actual = result.exceptionOrNull()?.message,
        )
    }

    @Test
    fun `GIVEN a server that is down WHEN downloading the version THEN stops early without asking for the chapters`() =
        runTest {
            listOf(
                HttpStatusCode(544, "Database timeout"),
                HttpStatusCode.TooManyRequests,
                HttpStatusCode.ServiceUnavailable,
            ).forEach { failureStatus ->
                // Given
                prepareScenario(
                    files = emptyMap(),
                    downloadedChapterIds = emptyList(),
                    outageStatus = failureStatus,
                )

                // When
                val result = useCase(
                    versionId = VERSION_ID,
                    contentVersion = CONTENT_VERSION,
                )

                // Then
                assertTrue(result.isFailure)
                assertTrue(
                    actual = server.requestedPaths.size <= MAX_REQUESTS_IN_AN_OUTAGE,
                    message = "$failureStatus took ${server.requestedPaths.size} requests",
                )
                assertTrue(server.requestedPaths.all { path -> "/books/" in path })
            }
        }

    @Test
    fun `GIVEN an update cut off by the server WHEN downloading again THEN asks only for the books still outdated`() =
        runTest {
            // Given
            prepareScenario(
                files = mapOf(GENESIS_BOOK_PATH to BOOK_JSON, MATTHEW_BOOK_PATH to BOOK_JSON),
                downloadedChapterIds = listOf(10L, 20L) +
                    chaptersOfOtherBooks(setOf(BookId.GEN, BookId.MAT)).map { it.id },
                failuresByPath = mapOf(MATTHEW_BOOK_PATH to 3),
            )
            verseDao.markChaptersOutdated(VERSION_ID)
            val interrupted = useCase(
                versionId = VERSION_ID,
                contentVersion = CONTENT_VERSION,
            )
            val requestsBeforeResuming = server.requestedPaths.size

            // When
            val resumed = useCase(
                versionId = VERSION_ID,
                contentVersion = CONTENT_VERSION,
            )

            // Then
            assertIs<BibleServerUnavailableException>(interrupted.exceptionOrNull())
            assertTrue(resumed.isSuccess)
            assertEquals(
                expected = listOf(MATTHEW_BOOK_PATH),
                actual = server.requestedPaths.drop(requestsBeforeResuming),
            )
        }

    private fun prepareScenario(
        files: Map<String, String>,
        otherBooksChapters: List<ChapterEntity> = chaptersOfOtherBooks(setOf(BookId.GEN, BookId.MAT)),
        downloadedChapterIds: List<Long> = otherBooksChapters.map { it.id },
        failuresByPath: Map<String, Int> = emptyMap(),
        outageStatus: HttpStatusCode? = null,
    ) {
        val abbreviationMapper = SupabaseBookAbbreviationMapper()
        server = StorageServer(
            filesByPath = files,
            failuresBeforeSuccessByPath = if (outageStatus == null) {
                failuresByPath
            } else {
                BookId.entries
                    .map(abbreviationMapper::map)
                    .flatMap { book -> listOf("bible/ACF/books/$CONTENT_VERSION/$book.json", "bible/ACF/$book/1.json") }
                    .associateWith { Int.MAX_VALUE }
            },
            failureStatus = outageStatus ?: HttpStatusCode.InternalServerError,
        )
        verseDao = InMemoryVerseDao(
            verses = listOf(
                VerseEntity(
                    id = 1L,
                    number = 1,
                    chapterId = 10L,
                    isRead = false,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                ),
                VerseEntity(
                    id = 2L,
                    number = 1,
                    chapterId = 20L,
                    isRead = false,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                ),
            ),
            downloadedChapterIds = downloadedChapterIds,
        )
        useCase = DownloadBooksInParallelUseCase(
            getPrioritizedBookIds = GetPrioritizedBookIdsUseCase(
                getPentateuchIds = GetPentateuchIdsUseCase(),
                getNewTestamentIds = GetNewTestamentIdsUseCase(),
            ),
            downloadChapters = DownloadChaptersUseCase(
                chapterDao = InMemoryChapterDao(
                    listOf(
                        ChapterEntity(
                            id = 10L,
                            number = 1,
                            bookId = BookId.GEN.name,
                            isRead = false,
                            readUpdatedAt = null,
                            isReadPendingSync = false,
                        ),
                        ChapterEntity(
                            id = 20L,
                            number = 1,
                            bookId = BookId.MAT.name,
                            isRead = false,
                            readUpdatedAt = null,
                            isReadPendingSync = false,
                        ),
                    ) + otherBooksChapters,
                ),
                bibleTextRepository = BibleTextRepositoryImpl(
                    localDataSource = BibleTextLocalDataSource(verseDao),
                    remoteDataSource = BibleTextRemoteDataSource(
                        supabaseBookAbbreviationMapper = abbreviationMapper,
                        bucketApi = server.bucketApi,
                    ),
                ),
            ),
        )
    }

    private companion object {
        const val VERSION_ID = "acf"
        const val NO_CONTENT_VERSION = ""
        const val CONTENT_VERSION = "1.1.0"

        // Why: the eight books open at once, three attempts each.
        const val MAX_REQUESTS_IN_AN_OUTAGE = 24
        const val GENESIS_PATH = "bible/ACF/Gn/1.json"
        const val MATTHEW_PATH = "bible/ACF/Mt/1.json"
        const val GENESIS_BOOK_PATH = "bible/ACF/books/$CONTENT_VERSION/Gn.json"
        const val MATTHEW_BOOK_PATH = "bible/ACF/books/$CONTENT_VERSION/Mt.json"
        const val CHAPTER_JSON = """{"chapter":1,"verses":[{"number":1,"text":"Verse one"}]}"""
        const val BOOK_JSON = """{"chapters":[$CHAPTER_JSON]}"""
    }
}
