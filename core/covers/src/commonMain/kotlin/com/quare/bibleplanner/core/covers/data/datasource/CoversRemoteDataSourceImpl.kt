package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.accept
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class CoversRemoteDataSourceImpl(
    private val httpClient: HttpClient,
) : CoversRemoteDataSource {
    private val connectTimeout: Duration = 15.seconds
    private val socketTimeout: Duration = 30.seconds

    override suspend fun fetchText(
        location: CoverFilesLocation,
        path: String,
    ): String = get(
        location = location,
        path = path,
        read = { response -> response.bodyAsText() },
    )

    override suspend fun fetchLines(
        location: CoverFilesLocation,
        path: String,
        onLine: suspend (String) -> Unit,
    ) {
        get(
            location = location,
            path = path,
            read = { response ->
                val channel = response.bodyAsChannel()
                while (true) {
                    val line = channel.readLine() ?: break
                    if (line.isNotEmpty()) onLine(line)
                }
            },
        )
    }

    private suspend fun <T> get(
        location: CoverFilesLocation,
        path: String,
        read: suspend (HttpResponse) -> T,
    ): T = httpClient
        .prepareGet(location.toUrl(path)) {
            // Why: the app's client accepts only JSON by default, and the packs are plain text.
            accept(ContentType.Any)
            // Why: a pack on a slow connection may take a while, so only a stalled download times out.
            timeout {
                requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                connectTimeoutMillis = connectTimeout.inWholeMilliseconds
                socketTimeoutMillis = socketTimeout.inWholeMilliseconds
            }
        }.execute { response ->
            check(response.status.isSuccess()) { "The covers' $path answered ${response.status.value}" }
            read(response)
        }

    // Why: the Worker reads the grant from the address, as for the episodes' files.
    private fun CoverFilesLocation.toUrl(path: String): String = URLBuilder(baseUrl)
        .appendPathSegments(path.split('/'))
        .apply { grant?.let { parameters.append(GRANT_PARAMETER, it) } }
        .buildString()

    private companion object {
        const val GRANT_PARAMETER = "grant"
    }
}
