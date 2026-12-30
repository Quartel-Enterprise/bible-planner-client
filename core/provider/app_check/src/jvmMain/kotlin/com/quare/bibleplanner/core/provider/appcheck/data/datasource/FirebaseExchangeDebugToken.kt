package com.quare.bibleplanner.core.provider.appcheck.data.datasource

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckDebugConfig
import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import com.quare.bibleplanner.core.provider.appcheck.domain.service.LoadAppCheckToken
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Duration

internal class FirebaseExchangeDebugToken(
    private val config: AppCheckDebugConfig,
    private val httpClient: HttpClient,
    private val json: Json,
) : LoadAppCheckToken {
    override suspend fun invoke(): AppCheckToken {
        // Why: an app's id is "1:<project number>:<platform>:<hash>".
        val project = config.appId.split(':')[1]
        val response = httpClient.post("$BASE_URL/$project/apps/${config.appId}:exchangeDebugToken") {
            header("x-goog-api-key", config.apiKey)
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("debug_token", config.debugToken) }.toString())
        }
        // Why: without the answer's text, which could repeat the token.
        check(response.status.isSuccess()) { "Firebase refused the debug token: ${response.status}" }
        val answer = json.parseToJsonElement(response.bodyAsText()).jsonObject
        return AppCheckToken(
            token = answer.getValue("token").jsonPrimitive.content,
            lifetime = Duration.parse(answer.getValue("ttl").jsonPrimitive.content),
        )
    }

    private companion object {
        const val BASE_URL = "https://firebaseappcheck.googleapis.com/v1/projects"
    }
}
