package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesResponseDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.domain.service.AppCheckTokenProvider
import io.github.jan.supabase.functions.Functions
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

internal class EpisodesRemoteDataSourceImpl(
    private val functions: Functions,
    private val httpClient: HttpClient,
    private val appCheckTokenProvider: AppCheckTokenProvider,
    json: Json,
) : EpisodesRemoteDataSource {
    // Why: optional fields may be left out of what the function answers, not only written as null.
    private val json = Json(json) { explicitNulls = false }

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

    // Why: the signed-in user's token, when there is one, goes along on its own; Pro episodes need it.
    private suspend fun invokeFunction(body: String): String {
        val appCheckToken = appCheckTokenProvider.getToken()
        return functions
            .invoke(FUNCTION_NAME) {
                contentType(ContentType.Application.Json)
                withAppCheck(appCheckToken)
                setBody(body)
            }.bodyAsText()
    }

    private fun HttpRequestBuilder.withAppCheck(token: String?) {
        if (token != null) header(APP_CHECK_HEADER, token)
    }

    private companion object {
        const val FUNCTION_NAME = "get-episode-access"
        const val SERIES_ACTION = "series"
        const val APP_CHECK_HEADER = "X-Firebase-AppCheck"
    }
}
