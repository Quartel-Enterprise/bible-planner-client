package com.quare.bibleplanner.feature.releasenotes.data.datasource

import com.quare.bibleplanner.core.utils.ioDispatcher
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext

/*
 * Why: www.bibleplanner.app/release-notes/<language>.json, every version's notes in one language. Any answer but a
 * success is "no feed" (a 404 for a language the site doesn't write them in), and a success may still be the site's
 * HTML page, which ReleaseNotesFeedParser tells apart. The host is www on purpose: the bare domain answers with a
 * redirect to it that carries no Access-Control-Allow-Origin, which a browser refuses for the web app.
 */
internal class SiteReleaseNotesRemoteDataSource(
    private val httpClient: HttpClient,
) : ReleaseNotesRemoteDataSource {
    override suspend fun fetchFeed(language: String): String? = withContext(ioDispatcher) {
        val response = httpClient.get("$BASE_URL/$language.json") {
            /*
             * Why: the app's client sends "Content-Type: application/json" with every request, which makes a browser
             * ask the site's permission first (a CORS preflight) when the web app, on another origin, reads the feed.
             * A plain text type keeps it a simple request, and a GET has no body for it to describe.
             */
            contentType(ContentType.Text.Plain)
        }
        if (response.status.isSuccess()) response.bodyAsText() else null
    }

    companion object {
        private const val BASE_URL = "https://www.bibleplanner.app/release-notes"
    }
}
