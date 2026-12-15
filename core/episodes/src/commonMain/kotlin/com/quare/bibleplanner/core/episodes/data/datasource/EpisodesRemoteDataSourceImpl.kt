package com.quare.bibleplanner.core.episodes.data.datasource

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.episodes.data.dto.CatalogRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.CatalogResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesResponseDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.data.exception.storeEpisodeFile
import com.quare.bibleplanner.core.provider.appcheck.APP_CHECK_HEADER
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.supabase.download.copyBodyTo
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
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.Sink
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class EpisodesRemoteDataSourceImpl(
    private val functions: Functions,
    private val httpClient: HttpClient,
    private val appCheckTokenProvider: AppCheckTokenProvider,
    private val freshSessionRunner: FreshSessionRunner,
    private val json: Json,
    private val mediaOrigin: EpisodeMediaOrigin,
) : EpisodesRemoteDataSource {
    // Why: a stuck attestation (old Play services, a first App Attest) sends the request without a token instead.
    private val appCheckTimeout: Duration = 10.seconds
    private val downloadConnectTimeout: Duration = 15.seconds
    private val downloadSocketTimeout: Duration = 30.seconds

    override suspend fun fetchCatalog(): List<SeriesDto> {
        val body = invokeFunction(
            json.encodeToString(
                CatalogRequestDto.serializer(),
                CatalogRequestDto(action = CATALOG_ACTION),
            ),
        )
        val response = json.decodeFromString(CatalogResponseDto.serializer(), body)
        mediaOrigin.update(response.mediaBaseUrl)
        return response.catalog.mapNotNull(::decodeSeriesOrNull)
    }

    private fun decodeSeriesOrNull(element: JsonElement): SeriesDto? = try {
        json.decodeFromJsonElement(SeriesDto.serializer(), element)
    } catch (exception: SerializationException) {
        Logger.w(exception) { "Skipping a catalog series that can't be read" }
        null
    }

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
        val response = json.decodeFromString(SeriesResponseDto.serializer(), body)
        mediaOrigin.update(response.mediaBaseUrl)
        return response.series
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
            .prepareGet(url) { withDownloadTimeout() }
            .execute { response ->
                if (!response.status.isSuccess()) throw EpisodeDownloadException(response.status.value)
                response.copyBodyTo(
                    destination = destination,
                    storeChunk = { write -> storeEpisodeFile(write) },
                    onBytes = onBytes,
                )
            }
    }

    override suspend fun downloadResumableFile(
        url: String,
        offset: Long,
        openSink: (Boolean) -> Sink,
        onBytes: (Long, Long?) -> Unit,
    ) {
        val isRangeRefused = httpClient
            .prepareGet(url) {
                withDownloadTimeout()
                if (offset > 0) header(HttpHeaders.Range, "bytes=$offset-")
            }.execute { response ->
                val contentRange = response.headers[HttpHeaders.ContentRange]
                if (offset > 0 && response.status == HttpStatusCode.RequestedRangeNotSatisfiable) {
                    // Why: the kept bytes are already the whole file when the app stopped before moving it into place.
                    val isWhole = contentRange?.substringAfterLast('/')?.toLongOrNull() == offset
                    if (isWhole) {
                        openSink(true)
                        onBytes(offset, offset)
                    }
                    return@execute !isWhole
                }
                if (!response.status.isSuccess()) throw EpisodeDownloadException(response.status.value)
                val isPartial = offset > 0 && response.status == HttpStatusCode.PartialContent
                // Why: a range the server chose to start elsewhere doesn't continue the kept bytes.
                if (isPartial && contentRange?.parseRangeStartOrNull() != offset) return@execute true
                // Why: a server that ignores the range sends the whole file again, which replaces the kept bytes.
                val keptBytes = if (isPartial) offset else 0L
                response.copyBodyTo(
                    destination = openSink(isPartial),
                    storeChunk = { write -> storeEpisodeFile(write) },
                    onBytes = { written, expected -> onBytes(keptBytes + written, expected?.plus(keptBytes)) },
                )
                false
            }
        if (isRangeRefused) {
            downloadResumableFile(
                url = url,
                offset = 0,
                openSink = openSink,
                onBytes = onBytes,
            )
        }
    }

    // Why: "bytes <start>-<end>/<total>", the answer to a range request.
    private fun String.parseRangeStartOrNull(): Long? = removePrefix(RANGE_UNIT)
        .substringBefore('-')
        .trim()
        .toLongOrNull()

    // Why: an episode's audio on a slow connection may take minutes, so only a stalled download times out.
    private fun HttpRequestBuilder.withDownloadTimeout() {
        timeout {
            requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
            connectTimeoutMillis = downloadConnectTimeout.inWholeMilliseconds
            socketTimeoutMillis = downloadSocketTimeout.inWholeMilliseconds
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
        const val RANGE_UNIT = "bytes "
        const val FUNCTION_NAME = "get-episode-access"
        const val SERIES_ACTION = "series"
        const val CATALOG_ACTION = "catalog"
    }
}
