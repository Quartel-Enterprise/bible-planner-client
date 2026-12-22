package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.verseannotations.data.dto.VerseNoteStateDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.BucketApi
import io.ktor.http.ContentType

internal class NoteDrawingRemoteStore(
    private val bucketApi: BucketApi,
    private val supabaseClient: SupabaseClient,
) {
    suspend fun upload(
        userId: String,
        noteId: String,
        text: String,
    ) {
        bucketApi.upload(
            path = getPath(
                userId = userId,
                noteId = noteId,
            ),
            data = text.encodeToByteArray(),
        ) {
            upsert = true
            contentType = ContentType.Application.Json
        }
    }

    // Why: the object keeps its path in every version, so without the nonce a browser's cache answers with an old one.
    suspend fun download(
        userId: String,
        noteId: String,
        drawingUpdatedAtEpochMillis: Long,
    ): String = bucketApi
        .downloadAuthenticated(
            getPath(
                userId = userId,
                noteId = noteId,
            ),
        ) {
            cacheNonce = drawingUpdatedAtEpochMillis.toString()
        }.decodeToString()

    suspend fun delete(
        userId: String,
        noteIds: List<String>,
    ) {
        bucketApi.delete(
            noteIds.map { noteId ->
                getPath(
                    userId = userId,
                    noteId = noteId,
                )
            },
        )
    }

    suspend fun fetchStates(
        userId: String,
        noteIds: List<String>,
    ): List<VerseNoteStateDto> = noteIds.chunked(MAX_IDS_PER_REQUEST).flatMap { ids ->
        fetchStatesOf(
            userId = userId,
            noteIds = ids,
        )
    }

    private suspend fun fetchStatesOf(
        userId: String,
        noteIds: List<String>,
    ): List<VerseNoteStateDto> = supabaseClient
        .from(TABLE)
        .select(Columns.list(ID_COLUMN, UPDATED_AT_COLUMN)) {
            filter {
                eq(USER_ID_COLUMN, userId)
                isIn(ID_COLUMN, noteIds)
            }
        }.decodeList()

    private fun getPath(
        userId: String,
        noteId: String,
    ): String = "$userId/$noteId.json"

    private companion object {
        const val TABLE = "verse_notes"
        const val ID_COLUMN = "id"
        const val USER_ID_COLUMN = "user_id"
        const val UPDATED_AT_COLUMN = "updated_at"

        // Why: the ids go in the address, and a login after weeks offline may bring more than one takes.
        const val MAX_IDS_PER_REQUEST = 50
    }
}
