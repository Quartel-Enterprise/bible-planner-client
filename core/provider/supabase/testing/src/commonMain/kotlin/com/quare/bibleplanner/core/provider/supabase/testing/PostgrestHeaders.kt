package com.quare.bibleplanner.core.provider.supabase.testing

import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.headers
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray

// The headers of a PostgREST answer to count=exact: which of the matching rows it carries, and how many match.
fun postgrestHeaders(
    rowsInPage: Int,
    matchingRows: Int,
): Headers = headers {
    append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
    val range = if (rowsInPage == 0) "*" else "0-${rowsInPage - 1}"
    append(HttpHeaders.ContentRange, "$range/$matchingRows")
}

// The headers of an answer with this body: a list is all the rows that match, anything else has no range.
fun jsonHeadersOf(body: String): Headers {
    val rows = runCatching { Json.parseToJsonElement(body) }.getOrNull() as? JsonArray
    return if (rows == null) {
        headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
    } else {
        postgrestHeaders(
            rowsInPage = rows.size,
            matchingRows = rows.size,
        )
    }
}
