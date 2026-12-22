package com.quare.bibleplanner.core.legal.data.datasource

import com.quare.bibleplanner.core.legal.data.model.LegalRemoteAnswer
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import com.quare.bibleplanner.core.model.legal.LegalPage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.accept
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headers
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class SiteLegalRemoteDataSourceTest {
    private val englishPrivacy = LegalTextKey(
        page = LegalPage.PRIVACY_POLICY,
        languageCode = "en",
    )
    private lateinit var dataSource: SiteLegalRemoteDataSource
    private lateinit var requests: List<HttpRequestData>

    @Test
    fun `GIVEN the site has the text WHEN fetching THEN gives the Markdown as it came and its ETag`() = runTest {
        // Given
        prepareScenario(etag = ETAG)

        // When
        val answer = dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = null,
        )

        // Then
        assertEquals(
            LegalRemoteAnswer.Text(
                markdown = MARKDOWN,
                etag = ETAG,
            ),
            answer,
        )
    }

    @Test
    fun `GIVEN the site sends no ETag WHEN fetching THEN the text has none`() = runTest {
        // Given
        prepareScenario(etag = null)

        // When
        val answer = dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = null,
        )

        // Then
        assertNull(assertIs<LegalRemoteAnswer.Text>(answer).etag)
    }

    @Test
    fun `GIVEN each page and language WHEN fetching THEN gets the file the site publishes for it`() = runTest {
        // Given
        prepareScenario()
        val keys = LegalPage.entries.flatMap { page ->
            listOf("en", "pt", "es").map { languageCode ->
                LegalTextKey(
                    page = page,
                    languageCode = languageCode,
                )
            }
        }

        // When
        keys.forEach { key ->
            dataSource.fetchMarkdown(
                key = key,
                etag = null,
            )
        }

        // Then
        assertEquals(
            listOf(
                "https://www.bibleplanner.app/legal/privacy.en.md",
                "https://www.bibleplanner.app/legal/privacy.pt.md",
                "https://www.bibleplanner.app/legal/privacy.es.md",
                "https://www.bibleplanner.app/legal/terms.en.md",
                "https://www.bibleplanner.app/legal/terms.pt.md",
                "https://www.bibleplanner.app/legal/terms.es.md",
            ),
            requests.map { it.url.toString() },
        )
        assertEquals(setOf(HttpMethod.Get), requests.map { it.method }.toSet())
    }

    @Test
    fun `GIVEN a client that asks for JSON WHEN fetching THEN accepts Markdown and any other type too`() = runTest {
        // Given
        prepareScenario()

        // When
        dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = null,
        )

        // Then
        val acceptedTypes = requests
            .single()
            .headers
            .getAll(HttpHeaders.Accept)
            .orEmpty()
            .flatMap { it.split(", ") }
        assertTrue(acceptedTypes.containsAll(listOf("text/markdown", "*/*")))
    }

    @Test
    fun `GIVEN the ETag of a saved text WHEN fetching THEN sends it`() = runTest {
        // Given
        prepareScenario()

        // When
        dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = ETAG,
        )

        // Then
        assertEquals(ETAG, requests.single().headers[HttpHeaders.IfNoneMatch])
    }

    @Test
    fun `GIVEN no saved ETag WHEN fetching THEN asks for the text without a condition`() = runTest {
        // Given
        prepareScenario()

        // When
        dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = null,
        )

        // Then
        assertNull(requests.single().headers[HttpHeaders.IfNoneMatch])
    }

    @Test
    fun `GIVEN the saved text is still the current one WHEN fetching THEN it is unchanged`() = runTest {
        // Given
        prepareScenario(
            status = HttpStatusCode.NotModified,
            body = "",
        )

        // When
        val answer = dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = ETAG,
        )

        // Then
        assertEquals(LegalRemoteAnswer.Unchanged, answer)
    }

    @Test
    fun `GIVEN a language the site does not have WHEN fetching THEN the text is missing`() = runTest {
        // Given
        prepareScenario(
            status = HttpStatusCode.NotFound,
            body = "<!DOCTYPE html><html></html>",
        )

        // When
        val answer = dataSource.fetchMarkdown(
            key = englishPrivacy,
            etag = null,
        )

        // Then
        assertEquals(LegalRemoteAnswer.Missing, answer)
    }

    @Test
    fun `GIVEN a server error WHEN fetching THEN fails`() = runTest {
        // Given
        prepareScenario(
            status = HttpStatusCode.ServiceUnavailable,
            body = "",
        )

        // When
        val result = runCatching {
            dataSource.fetchMarkdown(
                key = englishPrivacy,
                etag = ETAG,
            )
        }

        // Then
        assertNotNull(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN the device is offline WHEN fetching THEN fails`() = runTest {
        // Given
        prepareScenario(error = IOException("offline"))

        // When
        val result = runCatching {
            dataSource.fetchMarkdown(
                key = englishPrivacy,
                etag = ETAG,
            )
        }

        // Then
        assertEquals("offline", assertIs<IOException>(result.exceptionOrNull()).message)
    }

    private fun prepareScenario(
        status: HttpStatusCode = HttpStatusCode.OK,
        body: String = MARKDOWN,
        etag: String? = ETAG,
        error: IOException? = null,
    ) {
        val recordedRequests = mutableListOf<HttpRequestData>()
        requests = recordedRequests
        val engine = MockEngine { request ->
            recordedRequests += request
            error?.let { throw it }
            respond(
                content = body,
                status = status,
                headers = headers {
                    // The site names no charset, so the accents only survive read as UTF-8.
                    append(HttpHeaders.ContentType, "text/markdown")
                    etag?.let { append(HttpHeaders.ETag, it) }
                },
            )
        }
        // The app's client sends every relative request to its API and asks for JSON, as this one does.
        val httpClient = HttpClient(engine) {
            defaultRequest {
                url("https://api.example.test")
                accept(ContentType.Application.Json)
            }
        }
        dataSource = SiteLegalRemoteDataSource(httpClient)
    }

    private companion object {
        const val ETAG = "\"a1b2c3\""
        const val MARKDOWN = "---\ntitle: Política de Privacidade\nupdated: 2026-12-18\n---\n\nVocê não paga. 🚀\n"
    }
}
