package com.quare.bibleplanner.core.books.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.data.dto.SyncBookDto
import com.quare.bibleplanner.core.books.data.dto.SyncChapterDto
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.storage.BucketApi
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: one instance for the whole app, so its request limit covers a version download and single chapters together.
class BibleTextRemoteDataSource(
    private val supabaseBookAbbreviationMapper: SupabaseBookAbbreviationMapper,
    private val bucketApi: BucketApi,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
    private val downloadSemaphore = Semaphore(permits = MAX_CONCURRENT_DOWNLOADS)
    private val retryDelay: Duration = 2.seconds
    private val clientErrorStatusCodes = 400..499

    // Why: the path carries the content version, which lets the CDN cache the file for good.
    suspend fun fetchBook(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
    ): SyncBookDto {
        val fileName = "${getVersionPath(versionId)}/books/$contentVersion/${getBookDirectory(bookId)}.json"
        return json.decodeFromString(downloadBytes(fileName).decodeToString())
    }

    suspend fun fetchChapter(
        versionId: String,
        bookId: BookId,
        chapterNumber: Int,
    ): SyncChapterDto {
        val fileName = "${getVersionPath(versionId)}/${getBookDirectory(bookId)}/$chapterNumber.json"
        return json.decodeFromString(downloadBytes(fileName).decodeToString())
    }

    private fun getVersionPath(versionId: String): String = "bible/${versionId.uppercase()}"

    private fun getBookDirectory(bookId: BookId): String = supabaseBookAbbreviationMapper.map(bookId)

    private suspend fun downloadBytes(fileName: String): ByteArray {
        repeat(MAX_DOWNLOAD_ATTEMPTS - 1) {
            suspendRunCatching {
                downloadSemaphore.withPermit { bucketApi.downloadPublic(fileName) }
            }.onSuccess { bytes -> return bytes }
                .onFailure { throwable ->
                    if (!throwable.isRetryable()) throw throwable
                    Logger.e(throwable) { "Retrying $fileName after a failed attempt" }
                }
            delay(retryDelay)
        }
        return downloadSemaphore.withPermit { bucketApi.downloadPublic(fileName) }
    }

    /*
     * Why: a missing file comes back as a client error (Storage answers a 400 carrying 404 "not_found"), and
     * asking again only delays the fallback. A 429 is the exception, since it clears with time.
     */
    private fun Throwable.isRetryable(): Boolean = this !is RestException ||
        statusCode !in clientErrorStatusCodes ||
        statusCode == HttpStatusCode.TooManyRequests.value

    private companion object {
        /*
         * Why: kept below the HTTP client's per-host limit so other Supabase calls never queue behind a
         * download burst. Only the chapter files feel it now: they are served with no-cache, so every
         * request reaches the Storage server, and in production this many from a few devices at once
         * exhausted its connection pool and drew 429s. Book files take one request per book instead.
         */
        const val MAX_CONCURRENT_DOWNLOADS = 24
        const val MAX_DOWNLOAD_ATTEMPTS = 3
    }
}
