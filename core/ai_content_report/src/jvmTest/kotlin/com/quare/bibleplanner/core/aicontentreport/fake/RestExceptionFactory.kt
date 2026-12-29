package com.quare.bibleplanner.core.aicontentreport.fake

import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.exceptions.UnknownRestException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode

// A RestException needs a real response; its error is the body of the function, as Functions reports it.
internal suspend fun createRestException(
    status: HttpStatusCode,
    body: String,
): RestException {
    val response = HttpClient(
        MockEngine {
            respond(
                content = body,
                status = status,
            )
        },
    ).get("https://project.supabase.co/functions/v1/report-ai-content")
    return UnknownRestException(
        error = body,
        response = response,
    )
}
