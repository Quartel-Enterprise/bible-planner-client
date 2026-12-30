package com.quare.bibleplanner.core.provider.supabase.functions

import io.github.jan.supabase.functions.Functions
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

suspend fun <Request, Response> Functions.invokeJson(
    function: String,
    request: Request,
    requestSerializer: KSerializer<Request>,
    responseSerializer: KSerializer<Response>,
    json: Json,
): Response {
    val response = invoke(function) {
        contentType(ContentType.Application.Json)
        setBody(json.encodeToString(requestSerializer, request))
    }
    return json.decodeFromString(responseSerializer, response.bodyAsText())
}
