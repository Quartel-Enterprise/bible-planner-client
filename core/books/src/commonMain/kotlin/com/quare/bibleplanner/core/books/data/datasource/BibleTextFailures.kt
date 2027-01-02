package com.quare.bibleplanner.core.books.data.datasource

import io.github.jan.supabase.exceptions.RestException
import io.ktor.http.HttpStatusCode
import kotlinx.io.IOException

private val clientErrorStatusCodes = 400..499
private val temporaryClientErrorStatusCodes = setOf(
    HttpStatusCode.RequestTimeout.value,
    HttpStatusCode.TooManyRequests.value,
)

/*
 * Why: the server (5xx, its 544 included), its rate limit and the connection fail every file and clear with time. Any
 * other error, such as a file that can't be read, is about one file and must not stop the others. The Supabase client
 * turns every connection error into an IOException, and lets Ktor's timeouts, which are IOExceptions too, through.
 */
internal fun Throwable.isServerUnavailable(): Boolean = if (this is RestException) {
    statusCode !in clientErrorStatusCodes || statusCode in temporaryClientErrorStatusCodes
} else {
    this is IOException
}

// Why: Storage answers a missing file with a 400 whose body carries the 404, which is the status the exception has.
internal fun Throwable.isMissingFile(): Boolean = this is RestException && statusCode == HttpStatusCode.NotFound.value
