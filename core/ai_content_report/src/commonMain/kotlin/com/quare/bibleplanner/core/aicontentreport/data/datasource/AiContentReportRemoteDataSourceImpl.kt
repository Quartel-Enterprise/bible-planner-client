package com.quare.bibleplanner.core.aicontentreport.data.datasource

import com.quare.bibleplanner.core.aicontentreport.data.dto.AiContentReportRequestDto
import com.quare.bibleplanner.core.provider.supabase.isUnauthorized
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json

internal class AiContentReportRemoteDataSourceImpl(
    private val functions: Functions,
    private val freshSessionRunner: FreshSessionRunner,
    private val json: Json,
) : AiContentReportRemoteDataSource {
    override suspend fun send(request: AiContentReportRequestDto) {
        freshSessionRunner.run(
            isUnauthorized = { throwable -> throwable is RestException && throwable.isUnauthorized },
            call = {
                functions.invoke(FUNCTION_NAME) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(AiContentReportRequestDto.serializer(), request))
                }
            },
        )
    }

    private companion object {
        const val FUNCTION_NAME = "report-ai-content"
    }
}
