package com.quare.bibleplanner.core.plan.data.sync

import com.quare.bibleplanner.core.plan.data.dto.DayMetaDto
import com.quare.bibleplanner.core.provider.supabase.fetchAllUserRows
import com.quare.bibleplanner.core.provider.supabase.observeUserUpserts
import com.quare.bibleplanner.core.sync.domain.SyncRemoteStore
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import kotlinx.coroutines.flow.Flow

internal class DayMetaRemoteStore(
    private val supabaseClient: SupabaseClient,
    private val realtime: Realtime,
) : SyncRemoteStore<DayMetaDto> {
    override suspend fun upsert(dtos: List<DayMetaDto>) {
        supabaseClient.from(TABLE).upsert(dtos) {
            onConflict = PRIMARY_KEY
        }
    }

    override suspend fun fetch(userId: String): List<DayMetaDto> = supabaseClient.fetchAllUserRows(
        table = TABLE,
        userId = userId,
        primaryKey = PRIMARY_KEY,
    )

    override fun observeRemote(userId: String): Flow<DayMetaDto> = realtime.observeUserUpserts(
        table = TABLE,
        userId = userId,
    )

    private companion object {
        const val TABLE = "day_meta"
        const val PRIMARY_KEY = "user_id,week_number,day_number,plan_type"
    }
}
