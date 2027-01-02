package com.quare.bibleplanner.core.provider.supabase.testing

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/*
 * Why: a PostgREST that, like the real one, never answers with more than maxRows rows and says so only in the
 * Content-Range header. It reads the filters and the order of each request, so a test checks which rows come back
 * instead of how the request was written. Every var can change between two requests, in beforeRequest.
 */
class FakePostgrestServer(
    var rows: List<JsonObject>,
    var maxRows: Int,
) {
    private val notFilters = setOf("select", "order", "limit")
    val requests = mutableListOf<Url>()

    // Runs before each request is answered, with its position from 0. What it throws fails that request.
    var beforeRequest: (Int) -> Unit = {}

    // False drops the Content-Range header, as a proxy on the way may do.
    var isCountSent: Boolean = true

    // True answers every request with the first rows of the table, whatever it asks for.
    var areFiltersIgnored: Boolean = false

    // Not null answers with this error instead of rows.
    var errorStatus: HttpStatusCode? = null

    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "anon-key",
    ) {
        httpEngine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Unconfined
                addHandler { request ->
                    requests += request.url
                    beforeRequest(requests.lastIndex)
                    errorStatus?.let { status ->
                        return@addHandler respondJson(
                            content = """{"message":"The server failed"}""",
                            status = status,
                        )
                    }
                    val matching = findMatchingRows(request.url.parameters)
                    val page = matching.take(minOf(maxRows, request.url.parameters["limit"]?.toInt() ?: maxRows))
                    respond(
                        content = JsonArray(page).toString(),
                        status = if (page.size < matching.size) HttpStatusCode.PartialContent else HttpStatusCode.OK,
                        headers = getHeaders(
                            isCountAsked = "count=exact" in request.headers[PREFER_HEADER].orEmpty(),
                            rowsInPage = page.size,
                            matchingRows = matching.size,
                        ),
                    )
                }
            },
        )
        install(Postgrest)
    }

    private fun getHeaders(
        isCountAsked: Boolean,
        rowsInPage: Int,
        matchingRows: Int,
    ): Headers = if (isCountSent && isCountAsked) {
        postgrestHeaders(
            rowsInPage = rowsInPage,
            matchingRows = matchingRows,
        )
    } else {
        headersOf(HttpHeaders.ContentType, "application/json")
    }

    private fun findMatchingRows(parameters: Parameters): List<JsonObject> {
        val filters = parameters
            .entries()
            .filterNot { (name, _) -> areFiltersIgnored || name in notFilters }
            .flatMap { (name, values) -> values.map { value -> PostgrestFilterParser.parse(name, value) } }
        val matching = rows.filter { row -> filters.all { filter -> filter.matches(row) } }
        val orderedColumns = parameters["order"]?.split(",")?.map { it.substringBefore(".") }.orEmpty()
        return matching.sortedWith { first, second ->
            orderedColumns.firstNotNullOfOrNull { column ->
                compareColumn(
                    row = first,
                    column = column,
                    value = second.getText(column),
                ).takeIf { it != 0 }
            } ?: 0
        }
    }

    private companion object {
        const val PREFER_HEADER = "Prefer"
    }
}
