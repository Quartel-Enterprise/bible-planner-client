package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeProgressMapper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.room.dao.EpisodeProgressDao
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class EpisodeProgressRepositoryImpl(
    private val episodeProgressDao: EpisodeProgressDao,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
    private val progressMapper: EpisodeProgressMapper,
) : EpisodeProgressRepository {
    override fun observeBookProgress(bookId: BookId): Flow<List<EpisodeProgressModel>> = episodeProgressDao
        .observeBookProgress(bookSlugMapper.toSlug(bookId))
        .map { entities -> entities.mapNotNull(progressMapper::toModel) }

    override suspend fun saveProgress(
        bookId: BookId,
        episode: Int,
        language: Language,
        positionSeconds: Double,
        isFinished: Boolean,
    ) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        // Why: the DAO keeps an episode heard to the end heard when it's saved again from the start.
        episodeProgressDao.saveLocalProgress(
            EpisodeProgressEntity(
                book = bookSlugMapper.toSlug(bookId),
                episode = episode,
                language = languageMapper.toTag(language),
                positionSeconds = positionSeconds,
                isFinished = isFinished,
                updatedAtEpochMillis = now,
                finishedAtEpochMillis = now.takeIf { isFinished },
                unfinishedAtEpochMillis = null,
                isPendingSync = true,
            ),
        )
    }

    override suspend fun markListened(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        episodeProgressDao.markLocalFinished(
            book = bookSlugMapper.toSlug(bookId),
            episode = episode,
            language = languageMapper.toTag(language),
            finishedAt = currentTimestampProvider.getCurrentTimestamp(),
        )
    }

    override suspend fun markNotListened(
        bookId: BookId,
        episode: Int,
    ) {
        episodeProgressDao.markLocalUnfinished(
            book = bookSlugMapper.toSlug(bookId),
            episode = episode,
            unfinishedAt = currentTimestampProvider.getCurrentTimestamp(),
        )
    }
}
