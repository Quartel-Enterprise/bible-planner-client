package com.quare.bibleplanner.core.episodes.data.sync

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeProgressDto
import com.quare.bibleplanner.core.provider.supabase.USER_ID_COLUMN
import com.quare.bibleplanner.core.provider.supabase.observeUserUpserts
import com.quare.bibleplanner.core.sync.domain.SyncRemoteStore
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.flow.Flow

internal class EpisodeProgressRemoteStore(
    private val supabaseClient: SupabaseClient,
    private val realtime: Realtime,
) : SyncRemoteStore<EpisodeProgressDto> {
    override suspend fun upsert(dtos: List<EpisodeProgressDto>) {
        supabaseClient.from(TABLE).upsert(dtos) {
            onConflict = CONFLICT_COLUMNS
        }
    }

    override suspend fun fetch(userId: String): List<EpisodeProgressDto> = supabaseClient
        .from(TABLE)
        .select {
            filter { eq(USER_ID_COLUMN, userId) }
        }.decodeList()

    override fun observeRemote(userId: String): Flow<EpisodeProgressDto> = realtime.observeUserUpserts(
        table = TABLE,
        userId = userId,
    )

    private companion object {
        const val TABLE = "episode_progress"
        const val CONFLICT_COLUMNS = "user_id,book,episode,language"
    }
}
