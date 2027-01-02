package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.domain.exception.BibleServerUnavailableException
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class DownloadBooksInParallelUseCase(
    private val getPrioritizedBookIds: GetPrioritizedBookIdsUseCase,
    private val downloadChapters: DownloadChaptersUseCase,
) {
    private val bookSemaphore = Semaphore(permits = MAX_CONCURRENT_BOOKS)

    /*
     * Why: limits open books, not requests (chapters have a tighter limit); several open
     * books hide each book's write pause, measured ~2x faster than half this number.
     * Opening all 66 would only lose the priority order.
     * A book that fails on its own doesn't stop the others, but a server that is down stops them all: each would only
     * add its own failing requests. What was stored stays, and the next attempt goes on from there.
     */
    suspend operator fun invoke(
        versionId: String,
        contentVersion: String,
    ): Result<Unit> = suspendRunCatching {
        val results = coroutineScope {
            getPrioritizedBookIds()
                .map { bookId ->
                    async {
                        bookSemaphore.withPermit {
                            downloadChapters(
                                versionId = versionId,
                                bookId = bookId,
                                contentVersion = contentVersion,
                            ).onFailure { throwable ->
                                if (throwable is BibleServerUnavailableException) throw throwable
                            }
                        }
                    }
                }.awaitAll()
        }
        results.firstOrNull { it.isFailure }?.getOrThrow()
    }

    private companion object {
        const val MAX_CONCURRENT_BOOKS = 8
    }
}
