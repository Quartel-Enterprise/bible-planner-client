package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesResponseDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.data.exception.storeEpisodeFile
import com.quare.bibleplanner.core.provider.appcheck.APP_CHECK_HEADER
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.supabase.functions.AppCheckFetchedByCaller
import com.quare.bibleplanner.core.provider.supabase.isUnauthorized
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.exhausted
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlinx.io.Sink
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class EpisodesRemoteDataSourceImpl(
    private val functions: Functions,
    private val httpClient: HttpClient,
    private val appCheckTokenProvider: AppCheckTokenProvider,
    private val freshSessionRunner: FreshSessionRunner,
    private val json: Json,
) : EpisodesRemoteDataSource {
    // Why: a stuck attestation (old Play services, a first App Attest) sends the request without a token instead.
    private val appCheckTimeout: Duration = 10.seconds
    private val downloadConnectTimeout: Duration = 15.seconds
    private val downloadSocketTimeout: Duration = 30.seconds

    override suspend fun fetchSeries(book: String): SeriesDto {
        val body = invokeFunction(
            json.encodeToString(
                SeriesRequestDto.serializer(),
                SeriesRequestDto(
                    action = SERIES_ACTION,
                    book = book,
                ),
            ),
        )
        return json.decodeFromString(SeriesResponseDto.serializer(), body).series
    }

    override suspend fun fetchAccess(request: EpisodeAccessRequestDto): EpisodeAccessResponseDto {
        val body = invokeFunction(json.encodeToString(EpisodeAccessRequestDto.serializer(), request))
        return json.decodeFromString(EpisodeAccessResponseDto.serializer(), body)
    }

    // Why: the grant travels in the URL, so the Worker request carries no token of the user's.
    override suspend fun downloadText(url: String): String {
        val response = httpClient.get(url)
        if (!response.status.isSuccess()) throw EpisodeDownloadException(response.status.value)
        return response.bodyAsText()
    }

    override suspend fun downloadFile(
        url: String,
        destination: Sink,
        onBytes: (Long, Long?) -> Unit,
    ) {
        httpClient
            .prepareGet(url) {
                // Why: an episode's audio on a slow connection may take minutes, so only a stalled download times out.
                timeout {
                    requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                    connectTimeoutMillis = downloadConnectTimeout.inWholeMilliseconds
                    socketTimeoutMillis = downloadSocketTimeout.inWholeMilliseconds
                }
            }.execute { response ->
                if (!response.status.isSuccess()) throw EpisodeDownloadException(response.status.value)
                // Why: a compressed body's Content-Length counts the compressed bytes, which some engines keep.
                val expectedBytes = response.contentLength().takeIf {
                    response.headers[HttpHeaders.ContentEncoding] == null
                }
                val channel = response.bodyAsChannel()
                var writtenBytes = 0L
                while (!channel.exhausted()) {
                    val chunk = channel.readRemaining(CHUNK_BYTES)
                    writtenBytes += storeEpisodeFile { destination.transferFrom(chunk) }
                    onBytes(writtenBytes, expectedBytes)
                }
                // Why: a stream cut short without an error would otherwise be kept as an episode that stops early.
                if (expectedBytes != null && writtenBytes < expectedBytes) {
                    throw IOException("The episode file ended after $writtenBytes of $expectedBytes bytes")
                }
            }
    }

    // Why: the signed-in user's token, when there is one, goes along on its own; Pro episodes need it.
    // Why: a token left stale by an hour in the background is renewed, so a Pro person isn't asked to sign in again.
    private suspend fun invokeFunction(body: String): String = freshSessionRunner.run(
        isUnauthorized = { throwable -> throwable is RestException && throwable.isUnauthorized },
    ) {
        val appCheckToken = withTimeoutOrNull(appCheckTimeout) { appCheckTokenProvider.getToken() }
        functions
            .invoke(FUNCTION_NAME) {
                contentType(ContentType.Application.Json)
                withAppCheck(appCheckToken)
                setBody(body)
            }.bodyAsText()
    }

    private fun HttpRequestBuilder.withAppCheck(token: String?) {
        attributes.put(AppCheckFetchedByCaller, Unit)
        if (token != null) header(APP_CHECK_HEADER, token)
    }

    private companion object {
        const val FUNCTION_NAME = "get-episode-access"
        const val SERIES_ACTION = "series"
        const val CHUNK_BYTES = 64L * 1024
    }
}
