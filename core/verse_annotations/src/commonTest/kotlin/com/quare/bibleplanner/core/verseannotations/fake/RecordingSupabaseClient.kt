package com.quare.bibleplanner.core.verseannotations.fake

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Answers every request with one body, or each with what the handler makes of it.
internal class RecordingSupabaseClient(
    answer: (RecordedRequest) -> RecordedAnswer,
) {
    constructor(responseBody: String) : this(
        answer = {
            RecordedAnswer(
                status = HttpStatusCode.OK,
                body = responseBody,
            )
        },
    )

    // Requests sent in parallel must not touch the recorded list at once.
    private val answerMutex = Mutex()
    val requests = mutableListOf<RecordedRequest>()

    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "anon-key",
    ) {
        httpEngine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Unconfined
                addHandler { request ->
                    val recorded = RecordedRequest(
                        method = request.method,
                        path = request.url.encodedPath,
                        query = request.url.parameters.entries().associate { (name, values) ->
                            name to
                                values.joinToString(",")
                        },
                        headers = request.headers.entries().associate { (name, values) ->
                            name to
                                values.joinToString(",")
                        },
                        contentType = request.body.contentType?.toString()
                            ?: request.headers[HttpHeaders.ContentType],
                        body = request.body.toByteArray().decodeToString(),
                    )
                    val answered = answerMutex.withLock {
                        requests += recorded
                        answer(recorded)
                    }
                    respond(
                        content = answered.body,
                        status = answered.status,
                        headers = headersOf(
                            name = HttpHeaders.ContentType,
                            value = "application/json",
                        ),
                    )
                }
            },
        )
        install(Postgrest)
        install(Storage) {
            // The default cache needs an Android Context, which the Android host tests don't have.
            resumable { cache = MemoryResumableCache() }
        }
    }
}
