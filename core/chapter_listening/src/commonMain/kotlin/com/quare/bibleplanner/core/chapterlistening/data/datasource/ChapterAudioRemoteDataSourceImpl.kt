package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioResponseDto
import com.quare.bibleplanner.core.chapterlistening.data.exception.ChapterAudioDownloadException
import com.quare.bibleplanner.core.chapterlistening.data.exception.isUnauthorized
import com.quare.bibleplanner.core.chapterlistening.data.exception.storeChapterAudio
import com.quare.bibleplanner.core.provider.supabase.download.copyBodyTo
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.functions.Functions
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.io.Sink
import kotlinx.serialization.json.Json

internal class ChapterAudioRemoteDataSourceImpl(
    private val functions: Functions,
    private val httpClient: HttpClient,
    private val auth: Auth,
    private val json: Json,
    private val freshSessionRunner: FreshSessionRunner,
) : ChapterAudioRemoteDataSource {
    /*
     * Why: a chapter nobody has heard yet is generated during this call (~20–35 s) without sending a
     * byte, and a request for one already being generated waits up to 45 s on the server, both past
     * the client's 30 s request and OkHttp's 10 s read defaults. Only the request timeout applies,
     * since Supabase reports any other timeout as the missing connection a failed request means.
     */
    override suspend fun fetchChapterAudio(request: ChapterAudioRequestDto): ChapterAudioResponseDto =
        withFreshSession {
            val response = functions.invoke(FUNCTION_NAME) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(ChapterAudioRequestDto.serializer(), request))
                timeout {
                    requestTimeoutMillis = FUNCTION_TIMEOUT_MILLIS
                    socketTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                }
            }
            json.decodeFromString(ChapterAudioResponseDto.serializer(), response.bodyAsText())
        }

    override suspend fun downloadText(url: String): String = withFreshSession {
        fetchFromWorker(url) { response -> response.bodyAsText() }
    }

    override suspend fun downloadAudio(
        url: String,
        destination: Sink,
    ) {
        // Why: a renewal retries only a refused request, which fails before any byte reaches the destination.
        withFreshSession {
            fetchFromWorker(url) { response ->
                response.copyBodyTo(
                    destination = destination,
                    storeChunk = { write -> storeChapterAudio(write) },
                    onBytes = { _, _ -> },
                )
            }
        }
    }

    private suspend fun <T> withFreshSession(call: suspend () -> T): T = freshSessionRunner.run(
        isUnauthorized = Throwable::isUnauthorized,
        call = call,
    )

    // Why: the Worker serves the files only to a signed-in user, with the same token the function takes.
    private suspend fun <T> fetchFromWorker(
        url: String,
        read: suspend (HttpResponse) -> T,
    ): T {
        val token = auth.currentAccessTokenOrNull() ?: throw NotSignedInException()
        return httpClient
            .prepareGet(url) {
                bearerAuth(token)
                // Why: a long chapter on a slow connection may take minutes, so only a stalled download times out.
                timeout {
                    requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                    connectTimeoutMillis = DOWNLOAD_CONNECT_TIMEOUT_MILLIS
                    socketTimeoutMillis = DOWNLOAD_SOCKET_TIMEOUT_MILLIS
                }
            }.execute { response ->
                if (!response.status.isSuccess()) throw ChapterAudioDownloadException(response.status.value)
                read(response)
            }
    }

    private companion object {
        const val FUNCTION_NAME = "get-chapter-audio"
        const val FUNCTION_TIMEOUT_MILLIS = 90_000L
        const val DOWNLOAD_CONNECT_TIMEOUT_MILLIS = 15_000L
        const val DOWNLOAD_SOCKET_TIMEOUT_MILLIS = 30_000L
    }
}
