package com.quare.bibleplanner.windows.bridge.samplereading

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.APP_CHECK_HEADER
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsCoversAccess
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

// Why: sends the App Check token and the one action alone, so nothing of the sample reading leaves the device.
internal class SupabaseCoversAccess(
    private val serverUrl: String,
) : StoreScreenshotsCoversAccess {
    override suspend fun requestOrNull(appCheckToken: String): String? = HttpClient().use { client ->
        val response = client.post("$serverUrl/functions/v1/get-episode-access") {
            contentType(ContentType.Application.Json)
            header(APP_CHECK_HEADER, appCheckToken)
            setBody("""{"action":"covers"}""")
        }
        if (response.status.isSuccess()) {
            response.bodyAsText()
        } else {
            Logger.w { "The covers' access answered ${response.status.value}" }
            null
        }
    }
}
