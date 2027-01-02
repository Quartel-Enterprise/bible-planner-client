package com.quare.bibleplanner.core.books.data.datasource

import io.github.jan.supabase.exceptions.RestException
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerializationException

private val clientErrorStatusCodes = 400..499
private val temporaryClientErrorStatusCodes = setOf(
    HttpStatusCode.RequestTimeout.value,
    HttpStatusCode.TooManyRequests.value,
)

/*
 * Why: anything but an answer about the file itself is the server (5xx, its 544 included), its rate limit or the
 * connection, which clear with time. A file that came but can't be read is not.
 */
internal fun Throwable.isServerUnavailable(): Boolean = when (this) {
    is RestException -> statusCode !in clientErrorStatusCodes || statusCode in temporaryClientErrorStatusCodes
    is SerializationException -> false
    else -> true
}

// Why: Storage answers a missing file with a 400 whose body carries the 404, which is the status the exception has.
internal fun Throwable.isMissingFile(): Boolean = this is RestException && statusCode == HttpStatusCode.NotFound.value
