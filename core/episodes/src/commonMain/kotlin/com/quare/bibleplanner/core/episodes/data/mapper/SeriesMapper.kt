package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeMediaOrigin
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesPartDto
import com.quare.bibleplanner.core.episodes.data.model.PODCASTS_FOLDER
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.model.book.BookId

internal class SeriesMapper(
    private val languageMapper: EpisodeLanguageMapper,
    private val mediaOrigin: EpisodeMediaOrigin,
    private val bookSlugMapper: BookSlugMapper,
) {
    fun toModel(
        bookId: BookId,
        dto: SeriesDto,
    ): EpisodeSeriesModel {
        // Why: the folder's own name, whatever case the server wrote the book in.
        val bookSlug = bookSlugMapper.toSlug(bookId)
        // Why: read once, so every episode of the series points at the same origin.
        val baseUrl = mediaOrigin.baseUrl
        return EpisodeSeriesModel(
            bookId = bookId,
            episodeCount = dto.episodeCount,
            parts = dto.parts.mapNotNull(::toPart),
            episodes = dto.episodes
                .map { episode ->
                    toEpisode(
                        thumbnailDirectory = baseUrl?.let { origin ->
                            buildThumbnailDirectory(
                                baseUrl = origin,
                                bookSlug = bookSlug,
                                dto = episode,
                            )
                        },
                        dto = episode,
                    )
                }.filter { episode -> episode.languages.isNotEmpty() }
                .sortedBy(EpisodeModel::number),
            coverUrl = baseUrl?.let { origin ->
                dto.cover
                    ?.trim()
                    ?.trim('/')
                    ?.takeIf(String::isNotEmpty)
                    ?.let { cover -> "$origin/$PODCASTS_FOLDER/$bookSlug/$cover" }
            },
        )
    }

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

    // Why: the series JSON names an episode's first and last chapter, not every chapter between them.
    private fun toChapters(chapters: List<Int>?): IntRange? {
        val first = chapters?.minOrNull() ?: return null
        return first..chapters.max()
    }

    // Why: a language this app can't show (none today) is dropped rather than offered in the picker.
    private fun toEpisode(
        thumbnailDirectory: String?,
        dto: SeriesEpisodeDto,
    ): EpisodeModel = EpisodeModel(
        number = dto.number,
        chapters = toChapters(dto.chapters),
        version = dto.version,
        languages = dto.languages
            .mapNotNull { (tag, details) ->
                languageMapper.fromTag(tag)?.let { language ->
                    language to EpisodeLanguageDetailsModel(
                        title = details.title,
                        durationSeconds = details.seconds,
                        thumbnailUrl = thumbnailDirectory?.let { directory -> "$directory/$tag/$THUMBNAIL_FILE" },
                    )
                }
            }.toMap(),
    )

    // Why: the Worker serves a thumbnail with no grant at <origin>/podcasts/<book>/<NN>/v<k>/<language>/thumbnail.webp.
    private fun buildThumbnailDirectory(
        baseUrl: String,
        bookSlug: String,
        dto: SeriesEpisodeDto,
    ): String {
        val path = dto.path
            ?.trim()
            ?.trim('/')
            ?.takeIf(String::isNotEmpty)
            ?: buildFallbackPath(dto)
        return "$baseUrl/$PODCASTS_FOLDER/$bookSlug/$path"
    }

    // Why: a series.json without the version's folder names it "<NN>/v<k>", as the function does for its grants.
    private fun buildFallbackPath(dto: SeriesEpisodeDto): String =
        "${dto.number.toString().padStart(EPISODE_NUMBER_DIGITS, '0')}/v${dto.version}"

    private companion object {
        const val EPISODE_NUMBER_DIGITS = 2
        const val THUMBNAIL_FILE = "thumbnail.webp"
        const val PART_BOUNDS = 2
    }
}
