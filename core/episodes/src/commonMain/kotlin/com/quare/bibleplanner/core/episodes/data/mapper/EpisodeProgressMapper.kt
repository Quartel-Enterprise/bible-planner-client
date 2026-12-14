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
        updatedAt = toTimestamp(entity.updatedAtEpochMillis),
        finishedAt = entity.finishedAtEpochMillis?.let(::toTimestamp),
        unfinishedAt = entity.unfinishedAtEpochMillis?.let(::toTimestamp),
    )

    fun toEpochMillis(updatedAt: String): Long = Instant.parse(updatedAt).toEpochMilliseconds()

    // Why: a row finished by a build from before finished_at existed counts as finished when it was last saved.
    fun toFinishedAtEpochMillis(dto: EpisodeProgressDto): Long? =
        dto.finishedAt?.let(::toEpochMillis) ?: toEpochMillis(dto.updatedAt).takeIf { dto.isFinished }

    private fun toTimestamp(epochMillis: Long): String = Instant.fromEpochMilliseconds(epochMillis).toString()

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
