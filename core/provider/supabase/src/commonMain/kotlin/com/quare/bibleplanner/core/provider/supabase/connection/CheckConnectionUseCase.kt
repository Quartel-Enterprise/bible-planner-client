package com.quare.bibleplanner.core.provider.supabase.connection

import com.quare.bibleplanner.core.connection.domain.usecase.CheckConnection
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns

internal class CheckConnectionUseCase(
    private val supabaseClient: SupabaseClient,
) : CheckConnection {
    override suspend fun invoke(): Result<Unit> = suspendRunCatching {
        supabaseClient.from(TABLE).select(Columns.list(COLUMN)) { limit(count = 1) }
        Unit
    }

    private companion object {
        const val TABLE = "user_preferences"
        const val COLUMN = "key"
    }
}
