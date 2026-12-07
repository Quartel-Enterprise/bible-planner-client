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
        val book = bookSlugMapper.toSlug(bookId)
        val languageTag = languageMapper.toTag(language)
        val saved = episodeProgressDao.getProgress(
            book = book,
            episode = episode,
            language = languageTag,
        )
        episodeProgressDao.upsertProgress(
            EpisodeProgressEntity(
                book = book,
                episode = episode,
                language = languageTag,
                positionSeconds = positionSeconds,
                // Why: an episode heard to the end stays heard when it's played again from the start.
                isFinished = isFinished || saved?.isFinished == true,
                updatedAtEpochMillis = currentTimestampProvider.getCurrentTimestamp(),
                isPendingSync = true,
            ),
        )
    }
}
