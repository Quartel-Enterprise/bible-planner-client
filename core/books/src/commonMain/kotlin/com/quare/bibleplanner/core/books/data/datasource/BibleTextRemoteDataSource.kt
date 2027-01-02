package com.quare.bibleplanner.core.books.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.data.dto.SyncBookDto
import com.quare.bibleplanner.core.books.data.dto.SyncChapterDto
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.storage.BucketApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: one instance for the whole app, so its request limits cover every download running at the same time.
class BibleTextRemoteDataSource(
    private val supabaseBookAbbreviationMapper: SupabaseBookAbbreviationMapper,
    private val bucketApi: BucketApi,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    // Why: apart, so the chapter someone is waiting for doesn't queue behind the hundreds of a whole version.
    private val wholeVersionSemaphore = Semaphore(permits = MAX_WHOLE_VERSION_REQUESTS)
    private val singleChapterSemaphore = Semaphore(permits = MAX_SINGLE_CHAPTER_REQUESTS)
    private val firstRetryDelay: Duration = 2.seconds

    // Why: the path carries the content version, which lets the CDN cache the file for good.
    suspend fun fetchBook(
        versionId: String,
        bookId: BookId,
        contentVersion: String,
    ): SyncBookDto {
        val fileName = "${getVersionPath(versionId)}/books/$contentVersion/${getBookDirectory(bookId)}.json"
        val bytes = downloadForWholeVersion(fileName)
        return json.decodeFromString(bytes.decodeToString())
    }

    suspend fun fetchChapter(
        versionId: String,
        bookId: BookId,
        chapterNumber: Int,
        isWholeVersion: Boolean,
    ): SyncChapterDto {
        val fileName = "${getVersionPath(versionId)}/${getBookDirectory(bookId)}/$chapterNumber.json"
        val bytes = if (isWholeVersion) downloadForWholeVersion(fileName) else downloadForSingleChapter(fileName)
        return json.decodeFromString(bytes.decodeToString())
    }

    private fun getVersionPath(versionId: String): String = "bible/${versionId.uppercase()}"

    private fun getBookDirectory(bookId: BookId): String = supabaseBookAbbreviationMapper.map(bookId)

    // Why: waits with its permit, so a server in trouble gets fewer requests instead of the ones queued behind.
    private suspend fun downloadForWholeVersion(fileName: String): ByteArray = wholeVersionSemaphore.withPermit {
        downloadWithRetries(fileName) { bucketApi.downloadPublic(fileName) }
    }

    // Why: waits without its permit, so the few retrying don't hold back the chapter someone just opened.
    private suspend fun downloadForSingleChapter(fileName: String): ByteArray = downloadWithRetries(fileName) {
        singleChapterSemaphore.withPermit { bucketApi.downloadPublic(fileName) }
    }

    private suspend fun downloadWithRetries(
        fileName: String,
        download: suspend () -> ByteArray,
    ): ByteArray {
        var retryDelay = firstRetryDelay
        repeat(MAX_DOWNLOAD_ATTEMPTS - 1) {
            suspendRunCatching { download() }
                .onSuccess { bytes -> return bytes }
                .onFailure { throwable ->
                    // Why: asking again for a missing file only delays the fallback to the chapter files.
                    if (!throwable.isServerUnavailable()) throw throwable
                    Logger.e(throwable) { "Retrying $fileName after a failed attempt" }
                }
            delay(retryDelay)
            retryDelay *= RETRY_DELAY_FACTOR
        }
        return download()
    }

    private companion object {
        /*
         * Why: 24 together, kept below the HTTP client's per-host limit so other Supabase calls never queue behind a
         * download burst. Only the chapter files feel it now: they are served with no-cache, so every
         * request reaches the Storage server, and in production this many from a few devices at once
         * exhausted its connection pool and drew 429s. Book files take one request per book instead.
         */
        const val MAX_WHOLE_VERSION_REQUESTS = 20
        const val MAX_SINGLE_CHAPTER_REQUESTS = 4
        const val MAX_DOWNLOAD_ATTEMPTS = 3
        const val RETRY_DELAY_FACTOR = 2
    }
}
