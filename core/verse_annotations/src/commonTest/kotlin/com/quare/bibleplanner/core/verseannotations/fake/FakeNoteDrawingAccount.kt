package com.quare.bibleplanner.core.verseannotations.fake

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant

// The account's side of the drawings: the objects of the bucket and when each note's row last changed.
internal class FakeNoteDrawingAccount(
    noteUpdatedAtById: Map<String, Long> = emptyMap(),
    objects: Map<String, String> = emptyMap(),
) {
    private val noteUpdatedAtById = noteUpdatedAtById.toMutableMap()
    val objects = objects.toMutableMap()
    val supabase = RecordingSupabaseClient(answer = ::answer)

    // Holds the storage paths, or the whole bucket's name, whose requests fail.
    val failingPaths = mutableSetOf<String>()
    var onStorageRequest: (RecordedRequest) -> Unit = {}

    val storageRequests: List<RecordedRequest>
        get() = supabase.requests.filter { it.isStorage() }

    private fun answer(request: RecordedRequest): RecordedAnswer {
        if (!request.isStorage()) return ok(createRows(request))
        onStorageRequest(request)
        val objectPath = request.path.substringAfter("/$BUCKET").removePrefix("/")
        return when {
            BUCKET in failingPaths || objectPath in failingPaths -> RecordedAnswer(
                status = HttpStatusCode.InternalServerError,
                body = createError("Internal"),
            )

            request.method == HttpMethod.Delete -> {
                Json
                    .parseToJsonElement(request.body)
                    .jsonObject
                    .getValue("prefixes")
                    .jsonArray
                    .forEach { objects.remove(it.jsonPrimitive.content) }
                ok("[]")
            }

            request.method == HttpMethod.Get -> objects[objectPath]?.let(::ok) ?: RecordedAnswer(
                status = HttpStatusCode.BadRequest,
                body = createError("not_found"),
            )

            else -> {
                objects[objectPath] = request.body
                ok("{\"Key\":\"$BUCKET/$objectPath\",\"Id\":\"object-id\"}")
            }
        }
    }

    private fun createRows(request: RecordedRequest): String = noteUpdatedAtById
        .filterKeys { noteId -> noteId in request.query["id"].orEmpty() }
        .map { (noteId, updatedAt) ->
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive(noteId),
                    "updated_at" to JsonPrimitive(Instant.fromEpochMilliseconds(updatedAt).toString()),
                ),
            )
        }.toString()

    private fun createError(error: String): String =
        "{\"statusCode\":\"500\",\"error\":\"$error\",\"message\":\"$error\"}"

    private fun ok(body: String): RecordedAnswer = RecordedAnswer(
        status = HttpStatusCode.OK,
        body = body,
    )

    private fun RecordedRequest.isStorage(): Boolean = path.startsWith("/storage/")

    companion object {
        const val BUCKET = "note-drawings"
    }
}
