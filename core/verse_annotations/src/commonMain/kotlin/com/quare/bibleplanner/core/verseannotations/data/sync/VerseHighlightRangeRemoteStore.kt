package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.supabase.fetchAllUserRows
import com.quare.bibleplanner.core.provider.supabase.observeUserUpserts
import com.quare.bibleplanner.core.sync.domain.SyncRemoteStore
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseHighlightRangeDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.flow.Flow

internal class VerseHighlightRangeRemoteStore(
    private val supabaseClient: SupabaseClient,
    private val realtime: Realtime,
) : SyncRemoteStore<VerseHighlightRangeDto> {
    override suspend fun upsert(dtos: List<VerseHighlightRangeDto>) {
        supabaseClient.from(TABLE).upsert(dtos) {
            onConflict = PRIMARY_KEY
        }
    }

    override suspend fun fetch(userId: String): List<VerseHighlightRangeDto> = supabaseClient.fetchAllUserRows(
        table = TABLE,
        userId = userId,
        primaryKey = PRIMARY_KEY,
    )

    override fun observeRemote(userId: String): Flow<VerseHighlightRangeDto> = realtime.observeUserUpserts(
        table = TABLE,
        userId = userId,
    )

    private companion object {
        const val TABLE = "verse_highlight_ranges"
        const val PRIMARY_KEY = "user_id,bible_version_id,book_id,chapter_number,verse_number,start_offset"
    }
}
