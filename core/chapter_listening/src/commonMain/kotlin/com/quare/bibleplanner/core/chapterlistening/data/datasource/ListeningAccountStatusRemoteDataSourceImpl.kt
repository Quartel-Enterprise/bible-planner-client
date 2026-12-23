package com.quare.bibleplanner.core.chapterlistening.data.datasource

import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.exception.isUnauthorized
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import io.github.jan.supabase.functions.Functions
import io.ktor.client.plugins.timeout
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json

internal class ListeningAccountStatusRemoteDataSourceImpl(
    private val functions: Functions,
    private val json: Json,
    private val freshSessionRunner: FreshSessionRunner,
) : ListeningAccountStatusRemoteDataSource {
    override suspend fun fetchStatus(request: ListeningAccountStatusRequestDto): ListeningAccountStatusDto =
        freshSessionRunner.run(
            isUnauthorized = Throwable::isUnauthorized,
            call = {
                val response = functions.invoke(FUNCTION_NAME) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(ListeningAccountStatusRequestDto.serializer(), request))
                    // Why: the person waits for this before anything plays, and the record on the device can answer.
                    timeout { requestTimeoutMillis = FUNCTION_TIMEOUT_MILLIS }
                }
                json.decodeFromString(ListeningAccountStatusDto.serializer(), response.bodyAsText())
            },
        )

    private companion object {
        const val FUNCTION_NAME = "get-chapter-listening-status"
        const val FUNCTION_TIMEOUT_MILLIS = 5_000L
    }
}
