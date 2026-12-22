package com.quare.bibleplanner.core.verseannotations.data.sync

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.supabase.USER_ID_COLUMN
import com.quare.bibleplanner.core.provider.supabase.observeUserUpserts
import com.quare.bibleplanner.core.sync.domain.SyncRemoteStore
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.verseannotations.data.dto.UNKNOWN_DRAWING
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseNoteDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

internal class VerseNoteRemoteStore(
    private val supabaseClient: SupabaseClient,
    private val realtime: Realtime,
    private val noteDrawingTransfer: NoteDrawingTransfer,
) : SyncRemoteStore<VerseNoteDto> {
    private val logger = Logger.withTag("VerseNoteSync")

    /*
     * Why: the drawings go up first, so another device finds the object once the row names it. A failure is left to
     * the drawings' own synchronizer, which retries it, and the notes go on without them.
     */
    override suspend fun upsert(dtos: List<VerseNoteDto>) {
        dtos.firstOrNull { it.drawingUpdatedAt != null && it.drawingUpdatedAt != UNKNOWN_DRAWING }?.let { dto ->
            suspendRunCatching { noteDrawingTransfer.uploadPending(dto.userId) }
                .onFailure { error -> logger.w(error) { "The notes go up before their drawings" } }
        }
        val (unknownDrawings, knownDrawings) = dtos.partition { it.drawingUpdatedAt == UNKNOWN_DRAWING }
        if (knownDrawings.isNotEmpty()) {
            supabaseClient.from(TABLE).upsert(knownDrawings) {
                onConflict = CONFLICT_COLUMNS
            }
        }
        // Why: apart from the others, since the rows of one request all write the columns any of them has.
        if (unknownDrawings.isNotEmpty()) {
            supabaseClient.from(TABLE).upsert(unknownDrawings.map(::toRowWithoutDrawing)) {
                onConflict = CONFLICT_COLUMNS
            }
        }
    }

    override suspend fun fetch(userId: String): List<VerseNoteDto> = supabaseClient
        .from(TABLE)
        .select {
            filter { eq(USER_ID_COLUMN, userId) }
        }.decodeList()

    override fun observeRemote(userId: String): Flow<VerseNoteDto> = realtime.observeUserUpserts(
        table = TABLE,
        userId = userId,
    )

    private fun toRowWithoutDrawing(dto: VerseNoteDto): JsonObject =
        JsonObject(Json.encodeToJsonElement(dto).jsonObject - DRAWING_COLUMN)

    private companion object {
        const val CONFLICT_COLUMNS = "user_id,id"
        const val DRAWING_COLUMN = "drawing_updated_at"
        const val TABLE = "verse_notes"
    }
}
