package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import com.quare.bibleplanner.core.provider.supabase.functions.AppCheckFetchedByCaller
import com.quare.bibleplanner.core.provider.supabase.readBodyField
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.Functions
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.fromHttpToGmtDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock
import kotlin.time.Instant

// Why: get-windows-app-check of the backend, which asks the Microsoft Store about the app and mints the token.
internal class WindowsAppCheckDataSourceImpl(
    private val functions: Lazy<Functions>,
    private val json: Json,
) : WindowsAppCheckDataSource {
    override suspend fun fetchTicket(): String = invokeFunction(buildJsonObject { put("action", "ticket") })
        .readBody()
        .getValue("ticket")
        .jsonPrimitive.content

    override suspend fun exchangeOrNull(storeKey: String): AppCheckToken? {
        val response = try {
            invokeFunction(
                buildJsonObject {
                    put("action", "exchange")
                    put("store_id_key", storeKey)
                },
            )
        } catch (exception: RestException) {
            // Why: any other refusal says nothing of the key, which is still good for weeks.
            if (exception.readBodyField("code") == NOT_VERIFIED_CODE) return null
            throw exception
        }
        val body = response.readBody()
        return AppCheckToken(
            token = body.getValue("token").jsonPrimitive.content,
            lifetime = Instant.parse(body.getValue("expires_at").jsonPrimitive.content) - response.getServerTime(),
        )
    }

    private suspend fun invokeFunction(body: JsonObject): HttpResponse =
        functions.value.invoke("get-windows-app-check") {
            contentType(ContentType.Application.Json)
            // Why: every other call waits for the token this one is for, and so would this one, for itself.
            attributes.put(AppCheckFetchedByCaller, Unit)
            setBody(body.toString())
        }

    private suspend fun HttpResponse.readBody(): JsonObject = json.parseToJsonElement(bodyAsText()).jsonObject

    // Why: a computer with the wrong time would take a new token for one that ended, or keep one that did.
    private fun HttpResponse.getServerTime(): Instant = headers[HttpHeaders.Date]
        ?.let { date -> runCatching { date.fromHttpToGmtDate() }.getOrNull() }
        ?.let { date -> Instant.fromEpochMilliseconds(date.timestamp) }
        ?: Clock.System.now()

    private companion object {
        const val NOT_VERIFIED_CODE = "STORE_APP_NOT_VERIFIED"
    }
}
