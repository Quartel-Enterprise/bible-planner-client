package com.quare.bibleplanner.core.legal.data.datasource

import com.quare.bibleplanner.core.legal.data.model.LegalRemoteAnswer
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import com.quare.bibleplanner.core.utils.ioDispatcher
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.withContext

/*
 * Why: www.bibleplanner.app/legal/<page>.<language>.md, the Markdown the site's own legal pages are made of. The site
 * answers 404 for a language it doesn't write the legal texts in, and 304 when the ETag sent is the current text's.
 */
internal class SiteLegalRemoteDataSource(
    private val httpClient: HttpClient,
) : LegalRemoteDataSource {
    override suspend fun fetchMarkdown(
        key: LegalTextKey,
        etag: String?,
    ): LegalRemoteAnswer = withContext(ioDispatcher) {
        val response = httpClient.get("$BASE_URL/${key.page.slug}.${key.languageCode}.md") {
            // Why: the app's client accepts only JSON by default, and a host may refuse a type that isn't accepted.
            header(
                key = HttpHeaders.Accept,
                value = ACCEPTED_TYPES,
            )
            etag?.let {
                header(
                    key = HttpHeaders.IfNoneMatch,
                    value = it,
                )
            }
        }
        when (response.status) {
            HttpStatusCode.NotModified -> LegalRemoteAnswer.Unchanged

            HttpStatusCode.NotFound -> LegalRemoteAnswer.Missing

            else -> {
                check(response.status.isSuccess()) { "The legal page answered ${response.status.value}" }
                LegalRemoteAnswer.Text(
                    markdown = response.bodyAsText(),
                    etag = response.headers[HttpHeaders.ETag],
                )
            }
        }
    }

    private companion object {
        const val BASE_URL = "https://www.bibleplanner.app/legal"
        const val ACCEPTED_TYPES = "text/markdown, text/plain, */*"
    }
}
