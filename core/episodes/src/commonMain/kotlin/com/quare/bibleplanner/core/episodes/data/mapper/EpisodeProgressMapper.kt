package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeProgressDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.provider.room.entity.EpisodeProgressEntity
import kotlin.time.Instant

internal class EpisodeProgressMapper(
    private val languageMapper: EpisodeLanguageMapper,
) {
    fun toDto(
        userId: String,
        entity: EpisodeProgressEntity,
    ): EpisodeProgressDto = EpisodeProgressDto(
        userId = userId,
        book = entity.book,
        episode = entity.episode,
        language = entity.language,
        positionSeconds = entity.positionSeconds,
        isFinished = entity.isFinished,
        updatedAt = Instant.fromEpochMilliseconds(entity.updatedAtEpochMillis).toString(),
    )

    fun toEpochMillis(updatedAt: String): Long = Instant.parse(updatedAt).toEpochMilliseconds()

    // Why: progress saved in a language this app no longer offers can't be shown, so it's left out.
    fun toModel(entity: EpisodeProgressEntity): EpisodeProgressModel? =
        languageMapper.fromTag(entity.language)?.let { language ->
            EpisodeProgressModel(
                episode = entity.episode,
                language = language,
                positionSeconds = entity.positionSeconds,
                isFinished = entity.isFinished,
                updatedAtEpochMillis = entity.updatedAtEpochMillis,
            )
        }
}
