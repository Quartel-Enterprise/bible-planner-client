package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesPartDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.model.book.BookId

internal class SeriesMapper(
    private val languageMapper: EpisodeLanguageMapper,
) {
    fun toModel(
        bookId: BookId,
        dto: SeriesDto,
    ): EpisodeSeriesModel = EpisodeSeriesModel(
        bookId = bookId,
        episodeCount = dto.episodeCount,
        parts = dto.parts.mapNotNull(::toPart),
        episodes = dto.episodes
            .map(::toEpisode)
            .filter { episode -> episode.languages.isNotEmpty() }
            .sortedBy(EpisodeModel::number),
    )

    // Why: a part names its first and last episode; one written any other way can't be placed, so it's left out.
    private fun toPart(dto: SeriesPartDto): EpisodeSeriesPartModel? {
        if (dto.episodes.size != PART_BOUNDS) return null
        return EpisodeSeriesPartModel(
            id = dto.id,
            title = dto.title,
            firstEpisode = dto.episodes.first(),
            lastEpisode = dto.episodes.last(),
        )
    }

    // Why: a language this app can't show (none today) is dropped rather than offered in the picker.
    private fun toEpisode(dto: SeriesEpisodeDto): EpisodeModel = EpisodeModel(
        number = dto.number,
        chapters = dto.chapters.orEmpty(),
        version = dto.version,
        languages = dto.languages
            .mapNotNull { (tag, details) ->
                languageMapper.fromTag(tag)?.let { language ->
                    language to EpisodeLanguageDetailsModel(
                        title = details.title,
                        durationSeconds = details.seconds,
                    )
                }
            }.toMap(),
    )

    private companion object {
        const val PART_BOUNDS = 2
    }
}
