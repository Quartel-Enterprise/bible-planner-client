package com.quare.bibleplanner.core.covers.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.w3c.fetch.Request
import org.w3c.fetch.Response
import org.w3c.files.Blob
import org.w3c.workers.Cache
import org.w3c.workers.CacheQueryOptions

/*
 * Why: a browser has no files of the app's own, so the texts go in its Cache Storage, each under an address no server
 * answers. Its HTTP cache can't stand for it: each grant changes the files' addresses. The browser only offers it to
 * secure pages; any other reads nothing and fails to write, so it keeps today's icons.
 */
internal class BrowserCoverStore : CoverStore {
    private val anyRequest = CacheQueryOptions()

    override suspend fun readTextOrNull(path: String): String? = suspendRunCatching {
        runInBrowser {
            val stored = openCache()
                .match(
                    request = toAddress(path),
                    options = anyRequest,
                ).await()
                .unsafeCast<Response?>()
            if (stored == null) {
                null
            } else {
                val stream = stored.asDynamic().body.pipeThrough(js("new DecompressionStream('gzip')"))
                createResponse(stream).text().await()
            }
        }
    }.onFailure { error -> Logger.w(error) { "The cover file $path can't be read" } }.getOrNull()

    override suspend fun writeText(
        path: String,
        text: String,
    ) {
        runInBrowser {
            val stream = Blob(arrayOf(text)).asDynamic().stream().pipeThrough(js("new CompressionStream('gzip')"))
            // Why: read whole first, so a compression that fails never leaves half a file in the cache.
            val compressed = createResponse(stream).blob().await()
            openCache().put(toAddress(path), Response(compressed)).await()
        }
    }

    override suspend fun delete(path: String) {
        runInBrowser { openCache().deleteAddress(toAddress(path)) }
    }

    override suspend fun deleteFoldersExcept(folder: String?) {
        runInBrowser {
            val cache = openCache()
            cache
                .keys()
                .await()
                .map(Request::url)
                .filter { address ->
                    val path = address.substringAfter(ADDRESS_PREFIX)
                    '/' in path && path.substringBefore('/') != folder
                }.forEach { address -> cache.deleteAddress(address) }
        }
    }

    private suspend fun Cache.deleteAddress(address: String) {
        delete(
            request = address,
            options = anyRequest,
        ).await()
    }

    private suspend fun openCache(): Cache = window.caches.open(CACHE_NAME).await()

    private fun toAddress(path: String): String = "$ADDRESS_PREFIX$path"

    private fun createResponse(stream: dynamic): Response = Response(stream)

    // Why: a rejected Promise, or an API the page lacks, throws a JS Error that no catch of an Exception takes.
    private suspend fun <T> runInBrowser(block: suspend () -> T): T = try {
        block()
    } catch (throwable: Throwable) {
        if (throwable is Exception) throw throwable
        throw IllegalStateException("The browser's storage failed", throwable)
    }

    private companion object {
        const val CACHE_NAME = "bible-planner-covers"
        const val ADDRESS_PREFIX = "/covers-on-this-device/"
    }
}
