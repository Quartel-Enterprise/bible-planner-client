package com.quare.bibleplanner.core.verseannotations.data.sync

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.supabase.USER_ID_COLUMN
import com.quare.bibleplanner.core.provider.supabase.observeUserUpserts
import com.quare.bibleplanner.core.sync.domain.SyncRemoteStore
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseNoteDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.flow.Flow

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
        dtos.firstOrNull { it.drawingUpdatedAt != null }?.let { dto ->
            suspendRunCatching { noteDrawingTransfer.uploadPending(dto.userId) }
                .onFailure { error -> logger.w(error) { "The notes go up before their drawings" } }
        }
        supabaseClient.from(TABLE).upsert(dtos) {
            onConflict = "user_id,id"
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

    private companion object {
        const val TABLE = "verse_notes"
    }
}
