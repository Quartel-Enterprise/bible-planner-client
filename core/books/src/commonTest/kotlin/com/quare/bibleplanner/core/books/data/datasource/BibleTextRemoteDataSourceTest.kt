package com.quare.bibleplanner.core.books.data.datasource

import com.quare.bibleplanner.core.books.data.dto.SyncBookDto
import com.quare.bibleplanner.core.books.data.dto.SyncChapterDto
import com.quare.bibleplanner.core.books.data.dto.SyncVerseDto
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.books.fake.ThrowingBucketApi
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.supabase.testing.StorageServer
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.storage.BucketApi
import io.github.jan.supabase.storage.DownloadOptionBuilder
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val BOOK_PATH = "bible/ACF/books/1.1.0/Gn.json"
private const val CHAPTER_JSON =
    """{"chapter":1,"verses":[{"number":1,"text":"In the beginning","heading":"The creation"},""" +
        """{"number":2,"text":"And the earth was without form"}]}"""
private const val BOOK_JSON = """{"version":"ACF","book":"Gn","chapters":[$CHAPTER_JSON]}"""

@OptIn(ExperimentalCoroutinesApi::class)
internal class BibleTextRemoteDataSourceTest {
    private val chapterText = SyncChapterDto(
        chapter = 1,
        verses = listOf(
            SyncVerseDto(
                number = 1,
                text = "In the beginning",
                heading = "The creation",
            ),
            SyncVerseDto(
                number = 2,
                text = "And the earth was without form",
                heading = null,
            ),
        ),
    )
    private lateinit var dataSource: BibleTextRemoteDataSource
    private lateinit var server: StorageServer

    @Test
    fun `GIVEN a chapter file WHEN fetching the chapter THEN returns its verses with one request`() = runTest {
        // Given
        prepareScenario()

        // When
        val chapter = fetchChapter()

        // Then
        assertEquals(
            expected = chapterText,
            actual = chapter,
        )
        assertEquals(
            expected = listOf(CHAPTER_PATH),
            actual = server.requestedPaths,
        )
    }

    @Test
    fun `GIVEN a book file WHEN fetching the book of a content version THEN returns its chapters`() = runTest {
        // Given
        prepareScenario(files = mapOf(BOOK_PATH to BOOK_JSON))

        // When
        val book = fetchBook()

        // Then
        assertEquals(
            expected = SyncBookDto(chapters = listOf(chapterText)),
            actual = book,
        )
    }

    @Test
    fun `GIVEN a rate-limited chapter WHEN fetching it THEN waits and asks again until it answers`() = runTest {
        // Given
        prepareScenario(
            failuresBeforeSuccess = 2,
            failureStatus = HttpStatusCode.TooManyRequests,
        )

        // When
        val chapter = fetchChapter()

        // Then
        assertEquals(
            expected = chapterText,
            actual = chapter,
        )
        assertEquals(
            expected = 3,
            actual = server.requestedPaths.size,
        )
        // Two seconds, then twice as long.
        assertEquals(
            expected = 6_000L,
            actual = currentTime,
        )
    }

    @Test
    fun `GIVEN a server error that passes WHEN fetching the chapter THEN waits and asks again`() = runTest {
        // Given
        prepareScenario(
            failuresBeforeSuccess = 1,
            failureStatus = HttpStatusCode.InternalServerError,
        )

        // When
        val chapter = fetchChapter()

        // Then
        assertEquals(
            expected = chapterText,
            actual = chapter,
        )
        assertEquals(
            expected = 2,
            actual = server.requestedPaths.size,
        )
        assertTrue(currentTime > 0)
    }

    @Test
    fun `GIVEN a book file that fails once WHEN fetching the book THEN asks for it again`() = runTest {
        // Given
        server = StorageServer(
            filesByPath = mapOf(BOOK_PATH to BOOK_JSON),
            failuresBeforeSuccessByPath = mapOf(BOOK_PATH to 1),
        )
        prepareScenario(server.bucketApi)

        // When
        val book = fetchBook()

        // Then
        assertEquals(
            expected = SyncBookDto(chapters = listOf(chapterText)),
            actual = book,
        )
        assertEquals(
            expected = listOf(BOOK_PATH, BOOK_PATH),
            actual = server.requestedPaths,
        )
    }

    @Test
    fun `GIVEN a connection that drops once WHEN fetching the chapter THEN asks again`() = runTest {
        // Given
        val bucketApi = DroppingBucketApi(failuresBeforeSuccess = 1)
        prepareScenario(bucketApi)

        // When
        val chapter = fetchChapter()

        // Then
        assertEquals(
            expected = chapterText,
            actual = chapter,
        )
        assertEquals(
            expected = 2,
            actual = bucketApi.requests,
        )
    }

    @Test
    fun `GIVEN a chapter always rate-limited WHEN fetching it THEN gives up after a few attempts`() = runTest {
        // Given
        prepareScenario(
            failuresBeforeSuccess = Int.MAX_VALUE,
            failureStatus = HttpStatusCode.TooManyRequests,
        )

        // When
        val result = runCatching { fetchChapter() }

        // Then
        assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = MAX_DOWNLOAD_ATTEMPTS,
            actual = server.requestedPaths.size,
        )
    }

    @Test
    fun `GIVEN no connection WHEN fetching the chapter THEN gives up after a few attempts`() = runTest {
        // Given
        val bucketApi = DroppingBucketApi(failuresBeforeSuccess = Int.MAX_VALUE)
        prepareScenario(bucketApi)

        // When
        val result = runCatching { fetchChapter() }

        // Then
        assertIs<HttpRequestException>(result.exceptionOrNull())
        assertEquals(
            expected = MAX_DOWNLOAD_ATTEMPTS,
            actual = bucketApi.requests,
        )
    }

    @Test
    fun `GIVEN a missing chapter file WHEN fetching it THEN fails after a single request`() = runTest {
        // Given
        prepareScenario(files = emptyMap())

        // When
        val result = runCatching { fetchChapter() }

        // Then
        assertIs<RestException>(result.exceptionOrNull())
        assertEquals(
            expected = listOf(CHAPTER_PATH),
            actual = server.requestedPaths,
        )
    }

    @Test
    fun `GIVEN a burst of books and chapters WHEN fetching them together THEN one limit holds and all complete`() =
        runTest {
            // Given
            val bucketApi = GatedBucketApi()
            prepareScenario(bucketApi)
            var completedDownloads = 0

            // When
            repeat(BURST_SIZE) {
                backgroundScope.launch {
                    fetchChapter(isWholeVersion = true)
                    completedDownloads += 1
                }
                backgroundScope.launch {
                    fetchBook()
                    completedDownloads += 1
                }
            }
            runCurrent()
            val requestsBeforeAnyAnswer = bucketApi.activeRequests
            bucketApi.gate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                expected = MAX_WHOLE_VERSION_REQUESTS,
                actual = requestsBeforeAnyAnswer,
            )
            assertEquals(
                expected = MAX_WHOLE_VERSION_REQUESTS,
                actual = bucketApi.maxActiveRequests,
            )
            assertEquals(
                expected = BURST_SIZE * 2,
                actual = completedDownloads,
            )
        }

    @Test
    fun `GIVEN a whole version taking every request it may WHEN fetching a single chapter THEN asks for it at once`() =
        runTest {
            // Given
            val bucketApi = GatedBucketApi()
            prepareScenario(bucketApi)
            repeat(BURST_SIZE) {
                backgroundScope.launch { fetchChapter(isWholeVersion = true) }
            }
            runCurrent()

            // When
            backgroundScope.launch { fetchChapter(isWholeVersion = false) }
            runCurrent()

            // Then
            assertEquals(
                expected = MAX_WHOLE_VERSION_REQUESTS + 1,
                actual = bucketApi.activeRequests,
            )
        }

    @Test
    fun `GIVEN single chapters waiting to retry WHEN opening another one THEN asks for it without waiting`() = runTest {
        // Given
        val bucketApi = DroppingBucketApi(failuresBeforeSuccess = MAX_SINGLE_CHAPTER_REQUESTS)
        prepareScenario(bucketApi)
        repeat(MAX_SINGLE_CHAPTER_REQUESTS) {
            backgroundScope.launch { fetchChapter() }
        }
        runCurrent()

        // When
        val chapter = fetchChapter()

        // Then
        assertEquals(
            expected = chapterText,
            actual = chapter,
        )
        assertEquals(
            expected = 0L,
            actual = currentTime,
        )
    }

    private suspend fun fetchChapter(isWholeVersion: Boolean = false): SyncChapterDto = dataSource.fetchChapter(
        versionId = VERSION_ID,
        bookId = BookId.GEN,
        chapterNumber = 1,
        isWholeVersion = isWholeVersion,
    )

    private suspend fun fetchBook(): SyncBookDto = dataSource.fetchBook(
        versionId = VERSION_ID,
        bookId = BookId.GEN,
        contentVersion = CONTENT_VERSION,
    )

    private fun prepareScenario(
        files: Map<String, String> = mapOf(CHAPTER_PATH to CHAPTER_JSON),
        failuresBeforeSuccess: Int = 0,
        failureStatus: HttpStatusCode = HttpStatusCode.InternalServerError,
    ) {
        server = StorageServer(
            filesByPath = files,
            failuresBeforeSuccessByPath = mapOf(CHAPTER_PATH to failuresBeforeSuccess),
            failureStatus = failureStatus,
        )
        prepareScenario(server.bucketApi)
    }

    private fun prepareScenario(bucketApi: BucketApi) {
        dataSource = BibleTextRemoteDataSource(
            supabaseBookAbbreviationMapper = SupabaseBookAbbreviationMapper(),
            bucketApi = bucketApi,
        )
    }

    private companion object {
        const val VERSION_ID = "acf"
        const val CHAPTER_PATH = "bible/ACF/Gn/1.json"
        const val CONTENT_VERSION = "1.1.0"
        const val BURST_SIZE = 40
        const val MAX_WHOLE_VERSION_REQUESTS = 20
        const val MAX_SINGLE_CHAPTER_REQUESTS = 4
        const val MAX_DOWNLOAD_ATTEMPTS = 3
    }
}

private class DroppingBucketApi(
    private val failuresBeforeSuccess: Int,
) : ThrowingBucketApi() {
    var requests = 0
        private set

    override suspend fun downloadPublic(
        path: String,
        options: DownloadOptionBuilder.() -> Unit,
    ): ByteArray {
        requests += 1
        if (requests <= failuresBeforeSuccess) {
            throw HttpRequestException(
                message = "offline",
                request = HttpRequestBuilder(),
            )
        }
        return CHAPTER_JSON.encodeToByteArray()
    }
}

private class GatedBucketApi : ThrowingBucketApi() {
    val gate = CompletableDeferred<Unit>()
    var activeRequests = 0
        private set
    var maxActiveRequests = 0
        private set

    override suspend fun downloadPublic(
        path: String,
        options: DownloadOptionBuilder.() -> Unit,
    ): ByteArray {
        activeRequests += 1
        maxActiveRequests = maxOf(maxActiveRequests, activeRequests)
        gate.await()
        activeRequests -= 1
        return (if (path == BOOK_PATH) BOOK_JSON else CHAPTER_JSON).encodeToByteArray()
    }
}
