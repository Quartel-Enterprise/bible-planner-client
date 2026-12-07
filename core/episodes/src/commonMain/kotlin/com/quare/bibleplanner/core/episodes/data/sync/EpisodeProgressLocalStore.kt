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
        val remoteUpdatedAt = mapper.toEpochMillis(dto.updatedAt)
        val updated = episodeProgressDao.applyRemoteProgress(
            book = dto.book,
            episode = dto.episode,
            language = dto.language,
            positionSeconds = dto.positionSeconds,
            isFinished = dto.isFinished,
            remoteUpdatedAt = remoteUpdatedAt,
        )
        val isMissingLocally = episodeProgressDao.getProgress(
            book = dto.book,
            episode = dto.episode,
            language = dto.language,
        ) == null
        if (updated == 0 && isMissingLocally) {
            episodeProgressDao.upsertProgress(
                EpisodeProgressEntity(
                    book = dto.book,
                    episode = dto.episode,
                    language = dto.language,
                    positionSeconds = dto.positionSeconds,
                    isFinished = dto.isFinished,
                    updatedAtEpochMillis = remoteUpdatedAt,
                    isPendingSync = false,
                ),
            )
        }
        // Why: an episode heard to the end on another device stays heard here, even over a newer save of this one.
        if (dto.isFinished) {
            episodeProgressDao.markFinished(
                book = dto.book,
                episode = dto.episode,
                language = dto.language,
            )
        }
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
