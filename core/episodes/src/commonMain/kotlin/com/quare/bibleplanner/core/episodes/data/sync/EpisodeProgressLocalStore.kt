package com.quare.bibleplanner.core.episodes.data.sync

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeProgressDto
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeProgressMapper
import com.quare.bibleplanner.core.provider.room.dao.EpisodeProgressDao
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.sync.domain.SyncLocalStore
import kotlinx.coroutines.flow.Flow

internal class EpisodeProgressLocalStore(
    private val episodeProgressDao: EpisodeProgressDao,
    private val mapper: EpisodeProgressMapper,
) : SyncLocalStore<EpisodeProgressEntity, EpisodeProgressDto> {
    override fun observePending(): Flow<List<EpisodeProgressEntity>> = episodeProgressDao.getPendingSyncFlow()

    override suspend fun getPending(): List<EpisodeProgressEntity> = episodeProgressDao.getPendingSync()

    override suspend fun markSynced(entity: EpisodeProgressEntity) {
        episodeProgressDao.markSynced(
            book = entity.book,
            episode = entity.episode,
            language = entity.language,
            syncedUpdatedAt = entity.updatedAtEpochMillis,
        )
    }

    override suspend fun applyRemote(dto: EpisodeProgressDto) {
        episodeProgressDao.applyRemoteProgress(
            EpisodeProgressEntity(
                book = dto.book,
                episode = dto.episode,
                language = dto.language,
                positionSeconds = dto.positionSeconds,
                isFinished = dto.isFinished,
                updatedAtEpochMillis = mapper.toEpochMillis(dto.updatedAt),
                finishedAtEpochMillis = mapper.toFinishedAtEpochMillis(dto),
                unfinishedAtEpochMillis = dto.unfinishedAt?.let(mapper::toEpochMillis),
                isPendingSync = false,
            ),
        )
    }

    override fun toDto(
        userId: String,
        entity: EpisodeProgressEntity,
    ): EpisodeProgressDto = mapper.toDto(
        userId = userId,
        entity = entity,
    )

    override suspend fun clearLocal() {
        episodeProgressDao.deleteAll()
    }
}
