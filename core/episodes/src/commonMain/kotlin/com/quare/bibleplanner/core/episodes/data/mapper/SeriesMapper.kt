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
        // Why: read once, so every episode of the series points at the same origin.
        val bookDirectory = buildBookDirectoryOrNull(bookId)
        return EpisodeSeriesModel(
            bookId = bookId,
            episodeCount = dto.episodeCount,
            parts = dto.parts.mapNotNull(::toPart),
            episodes = dto.episodes
                .map { episode ->
                    toEpisode(
                        bookDirectory = bookDirectory,
                        dto = episode,
                    )
                }.filter { episode -> episode.languages.isNotEmpty() }
                .sortedBy(EpisodeModel::number),
            coverUrl = buildPictureUrlOrNull(
                bookDirectory = bookDirectory,
                path = dto.cover,
            ),
        )
    }

    // Why: a download reads the drawing of one episode, with no need for the rest of its series.
    fun toDrawingUrlOrNull(
        bookId: BookId,
        dto: SeriesEpisodeDto,
    ): String? = buildPictureUrlOrNull(
        bookDirectory = buildBookDirectoryOrNull(bookId),
        path = dto.thumbnail,
    )

    // Why: the folder's own name, whatever case the server wrote the book in; null while the origin isn't known.
    private fun buildBookDirectoryOrNull(bookId: BookId): String? = mediaOrigin.baseUrl?.let { origin ->
        "$origin/$PODCASTS_FOLDER/${bookSlugMapper.toSlug(bookId)}"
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
        bookDirectory: String?,
        dto: SeriesEpisodeDto,
    ): EpisodeModel {
        val drawingUrl = buildPictureUrlOrNull(
            bookDirectory = bookDirectory,
            path = dto.thumbnail,
        )
        val versionPath = dto.path.toPathOrNull() ?: buildFallbackPath(dto)
        return EpisodeModel(
            number = dto.number,
            chapters = toChapters(dto.chapters),
            version = dto.version,
            drawingUrl = drawingUrl,
            languages = dto.languages
                .mapNotNull { (tag, details) ->
                    languageMapper.fromTag(tag)?.let { language ->
                        language to EpisodeLanguageDetailsModel(
                            title = details.title,
                            durationSeconds = details.seconds,
                            thumbnailUrl = drawingUrl ?: buildPictureUrlOrNull(
                                bookDirectory = bookDirectory,
                                path = "$versionPath/$tag/$PAINTED_THUMBNAIL_FILE",
                            ),
                        )
                    }
                }.toMap(),
        )
    }

    // Why: the Worker serves a cover, a drawing and a painted thumbnail with no grant, each under its book's folder.
    private fun buildPictureUrlOrNull(
        bookDirectory: String?,
        path: String?,
    ): String? {
        val picturePath = path.toPathOrNull()
        return if (bookDirectory == null || picturePath == null) null else "$bookDirectory/$picturePath"
    }

    private fun String?.toPathOrNull(): String? = this
        ?.trim()
        ?.trim('/')
        ?.takeIf(String::isNotEmpty)

    // Why: a series.json without the version's folder names it "<NN>/v<k>", as the function does for its grants.
    private fun buildFallbackPath(dto: SeriesEpisodeDto): String =
        "${dto.number.toString().padStart(EPISODE_NUMBER_DIGITS, '0')}/v${dto.version}"

    private companion object {
        const val EPISODE_NUMBER_DIGITS = 2
        const val PAINTED_THUMBNAIL_FILE = "thumbnail.webp"
        const val PART_BOUNDS = 2
    }
}
