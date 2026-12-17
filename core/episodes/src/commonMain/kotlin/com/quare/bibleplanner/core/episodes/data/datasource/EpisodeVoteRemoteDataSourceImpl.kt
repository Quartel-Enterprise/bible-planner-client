package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeVoteDto
import com.quare.bibleplanner.core.episodes.data.model.EpisodeVoteKeyModel
import com.quare.bibleplanner.core.provider.supabase.USER_ID_COLUMN
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.PostgrestRequestBuilder

internal class EpisodeVoteRemoteDataSourceImpl(
    private val supabaseClient: SupabaseClient,
) : EpisodeVoteRemoteDataSource {
    override suspend fun fetchVoteOrNull(key: EpisodeVoteKeyModel): EpisodeVoteDto? = supabaseClient
        .from(TABLE)
        .select(Columns.raw(SELECTED_COLUMNS)) {
            filterBy(key)
        }.decodeSingleOrNull()

    override suspend fun upsert(dto: EpisodeVoteDto) {
        supabaseClient.from(TABLE).upsert(dto) {
            onConflict = CONFLICT_COLUMNS
        }
    }

    override suspend fun delete(key: EpisodeVoteKeyModel) {
        supabaseClient.from(TABLE).delete {
            filterBy(key)
        }
    }

    private fun PostgrestRequestBuilder.filterBy(key: EpisodeVoteKeyModel) {
        filter {
            eq(USER_ID_COLUMN, key.userId)
            eq(BOOK_COLUMN, key.book)
            eq(EPISODE_COLUMN, key.episode)
        }
    }

    private companion object {
        const val TABLE = "episode_votes"
        const val BOOK_COLUMN = "book"
        const val EPISODE_COLUMN = "episode"
        const val SELECTED_COLUMNS = "user_id,book,episode,vote,language"
        const val CONFLICT_COLUMNS = "user_id,book,episode"
    }
}
