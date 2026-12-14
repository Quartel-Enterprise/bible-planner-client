package com.quare.bibleplanner.core.provider.supabase.download

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.utils.io.exhausted
import io.ktor.utils.io.readRemaining
import kotlinx.io.IOException
import kotlinx.io.Sink

private const val CHUNK_BYTES = 64L * 1024

/*
 * Why: the chapter audio and the episode downloads stream a Worker's file to disk alike. storeChunk wraps each write,
 * so a full disk reads as the caller's storage failure rather than the missing connection a failed read means.
 */
suspend fun HttpResponse.copyBodyTo(
    destination: Sink,
    storeChunk: (() -> Long) -> Long,
    onBytes: (Long, Long?) -> Unit,
) {
    // Why: a compressed body's Content-Length counts the compressed bytes, which some engines keep.
    val expectedBytes = contentLength().takeIf { headers[HttpHeaders.ContentEncoding] == null }
    val channel = bodyAsChannel()
    var writtenBytes = 0L
    while (!channel.exhausted()) {
        val chunk = channel.readRemaining(CHUNK_BYTES)
        writtenBytes += storeChunk { destination.transferFrom(chunk) }
        onBytes(writtenBytes, expectedBytes)
    }
    /*
     * Why: a stream cut short without an error would otherwise be kept as a file that stops early; a browser hides a
     * cross-origin Content-Encoding, so only a body shorter than announced counts as cut.
     */
    if (expectedBytes != null && writtenBytes < expectedBytes) {
        throw IOException("The download ended after $writtenBytes of $expectedBytes bytes")
    }
}
