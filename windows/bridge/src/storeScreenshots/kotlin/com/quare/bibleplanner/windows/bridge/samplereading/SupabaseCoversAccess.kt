package com.quare.bibleplanner.windows.bridge.samplereading

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.APP_CHECK_HEADER
import com.quare.bibleplanner.storescreenshots.COVERS_ACTION
import com.quare.bibleplanner.storescreenshots.COVERS_FUNCTION_PATH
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
    private val client = HttpClient()

    override suspend fun requestOrNull(appCheckToken: String): String? {
        val response = client.post("$serverUrl$COVERS_FUNCTION_PATH") {
            contentType(ContentType.Application.Json)
            header(APP_CHECK_HEADER, appCheckToken)
            setBody("""{"action":"$COVERS_ACTION"}""")
        }
        return if (response.status.isSuccess()) {
            response.bodyAsText()
        } else {
            Logger.w { "The covers' access answered ${response.status.value}" }
            null
        }
    }
}
