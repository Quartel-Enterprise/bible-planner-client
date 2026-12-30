package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeMediaOrigin
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeLanguageDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesPartDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class SeriesMapperTest {
    private val mediaOrigin = EpisodeMediaOrigin()
    private val mapper = SeriesMapper(
        languageMapper = EpisodeLanguageMapper(),
        mediaOrigin = mediaOrigin,
        bookSlugMapper = BookSlugMapper(),
    )

    @Test
    fun `GIVEN a published series WHEN mapping THEN keeps the book the count and each episode with its languages`() {
        // Given
        val dto = series(
            episodes = listOf(
                episode(
                    number = 1,
                    chapters = listOf(
                        1,
                        2,
                    ),
                    languages = mapOf(
                        "pt-BR" to language(
                            title = "No princípio",
                            seconds = 800,
                        ),
                        "en" to language(
                            title = "In the beginning",
                            seconds = 790,
                        ),
                        "es" to language(
                            title = "En el principio",
                            seconds = 795,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(BookId.GEN, model.bookId)
        assertEquals(16, model.episodeCount)
        assertEquals(
            listOf(
                EpisodeModel(
                    number = 1,
                    chapters = 1..2,
                    version = 1,
                    drawingUrl = null,
                    languages = mapOf(
                        Language.PORTUGUESE_BRAZIL to EpisodeLanguageDetailsModel(
                            title = "No princípio",
                            durationSeconds = 800,
                            thumbnailUrl = null,
                        ),
                        Language.ENGLISH to EpisodeLanguageDetailsModel(
                            title = "In the beginning",
                            durationSeconds = 790,
                            thumbnailUrl = null,
                        ),
                        Language.SPANISH to EpisodeLanguageDetailsModel(
                            title = "En el principio",
                            durationSeconds = 795,
                            thumbnailUrl = null,
                        ),
                    ),
                ),
            ),
            model.episodes,
        )
    }

    @Test
    fun `GIVEN an episode in a language the app does not know WHEN mapping THEN drops that language`() {
        // Given
        val dto = series(
            episodes = listOf(
                episode(
                    number = 1,
                    chapters = null,
                    languages = mapOf(
                        "pt-BR" to language(
                            title = "No princípio",
                            seconds = 800,
                        ),
                        "fr" to language(
                            title = "Au commencement",
                            seconds = 810,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            setOf(Language.PORTUGUESE_BRAZIL),
            model.episodes
                .single()
                .languages.keys,
        )
    }

    @Test
    fun `GIVEN an episode only in languages the app does not know WHEN mapping THEN drops the episode`() {
        // Given
        val dto = series(
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                    languages = mapOf(
                        "en" to language(
                            title = "Before we begin",
                            seconds = 275,
                        ),
                    ),
                ),
                episode(
                    number = 1,
                    chapters = null,
                    languages = mapOf(
                        "fr" to language(
                            title = "Au commencement",
                            seconds = 810,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(listOf(0), model.episodes.map(EpisodeModel::number))
    }

    @Test
    fun `GIVEN episodes out of order WHEN mapping THEN sorts them by number`() {
        // Given
        val dto = series(
            episodes = listOf(2, 0, 1).map { number ->
                episode(
                    number = number,
                    chapters = null,
                    languages = mapOf(
                        "en" to language(
                            title = "Episode $number",
                            seconds = 600,
                        ),
                    ),
                )
            },
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            listOf(
                0,
                1,
                2,
            ),
            model.episodes.map(EpisodeModel::number),
        )
    }

    @Test
    fun `GIVEN an introduction without chapters WHEN mapping THEN it covers no chapter`() {
        // Given
        val dto = series(
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                    languages = mapOf(
                        "en" to language(
                            title = "Before we begin",
                            seconds = 275,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertNull(model.episodes.single().chapters)
    }

    @Test
    fun `GIVEN the first and last chapter of an episode WHEN mapping THEN it covers every chapter between them`() {
        // Given
        val dto = series(
            episodes = listOf(
                episode(
                    number = 3,
                    chapters = listOf(
                        6,
                        9,
                    ),
                    languages = mapOf(
                        "en" to language(
                            title = "The flood",
                            seconds = 600,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(6..9, model.episodes.single().chapters)
    }

    @Test
    fun `GIVEN parts with and without two bounds WHEN mapping THEN keeps only those with a first and last`() {
        // Given
        val dto = series(
            parts = listOf(
                SeriesPartDto(
                    id = "origins",
                    title = "As origens",
                    episodes = listOf(
                        1,
                        4,
                    ),
                ),
                SeriesPartDto(
                    id = "single",
                    title = "Um só",
                    episodes = listOf(5),
                ),
                SeriesPartDto(
                    id = "three",
                    title = "Três",
                    episodes = listOf(
                        6,
                        7,
                        8,
                    ),
                ),
                SeriesPartDto(
                    id = "empty",
                    title = "Vazia",
                    episodes = emptyList(),
                ),
            ),
            episodes = emptyList(),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeSeriesPartModel(
                    id = "origins",
                    title = "As origens",
                    firstEpisode = 1,
                    lastEpisode = 4,
                ),
            ),
            model.parts,
        )
    }

    @Test
    fun `GIVEN a known origin and an episode path WHEN mapping THEN each language has its thumbnail there`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = listOf(
                episode(
                    number = 1,
                    chapters = null,
                    version = 1,
                    path = "01/v3",
                    languages = mapOf(
                        "pt-BR" to language(
                            title = "No princípio",
                            seconds = 800,
                        ),
                        "en" to language(
                            title = "In the beginning",
                            seconds = 790,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(
                Language.PORTUGUESE_BRAZIL to "$MEDIA_ORIGIN/podcasts/genesis/01/v3/pt-BR/thumbnail.webp",
                Language.ENGLISH to "$MEDIA_ORIGIN/podcasts/genesis/01/v3/en/thumbnail.webp",
            ),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN a series naming its book in another case WHEN mapping THEN the thumbnail uses the book folder`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                    version = 1,
                    path = "00/v1",
                    languages = mapOf(
                        "en" to language(
                            title = "Before we begin",
                            seconds = 300,
                        ),
                    ),
                ),
            ),
        ).copy(book = " Genesis")

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(Language.ENGLISH to "$MEDIA_ORIGIN/podcasts/genesis/00/v1/en/thumbnail.webp"),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN no episode path WHEN mapping THEN the thumbnail folder is the padded number and version`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = listOf(
                episode(
                    number = 3,
                    chapters = null,
                    version = 2,
                    languages = mapOf(
                        "es" to language(
                            title = "Episodio 3",
                            seconds = 600,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(Language.SPANISH to "$MEDIA_ORIGIN/podcasts/genesis/03/v2/es/thumbnail.webp"),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN a blank episode path WHEN mapping THEN the thumbnail folder is the padded number and version`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = listOf(
                episode(
                    number = 3,
                    chapters = null,
                    version = 2,
                    path = " / ",
                    languages = mapOf(
                        "es" to language(
                            title = "Episodio 3",
                            seconds = 600,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(Language.SPANISH to "$MEDIA_ORIGIN/podcasts/genesis/03/v2/es/thumbnail.webp"),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN no path and episode 12 WHEN mapping THEN the thumbnail folder is 12 and its version`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = listOf(
                episode(
                    number = 12,
                    chapters = null,
                    version = 1,
                    languages = mapOf(
                        "en" to language(
                            title = "Episode 12",
                            seconds = 600,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(Language.ENGLISH to "$MEDIA_ORIGIN/podcasts/genesis/12/v1/en/thumbnail.webp"),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN an origin sent with a trailing slash WHEN mapping THEN the thumbnail has no double slash`() {
        // Given
        mediaOrigin.update("$MEDIA_ORIGIN/")
        val dto = series(
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                    path = "00/v1",
                    languages = mapOf(
                        "en" to language(
                            title = "Before we begin",
                            seconds = 275,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(Language.ENGLISH to "$MEDIA_ORIGIN/podcasts/genesis/00/v1/en/thumbnail.webp"),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN no known origin WHEN mapping an episode with its path THEN it has no thumbnail`() {
        // Given
        val dto = series(
            episodes = listOf(
                episode(
                    number = 1,
                    chapters = null,
                    path = "01/v1",
                    languages = mapOf(
                        "pt-BR" to language(
                            title = "No princípio",
                            seconds = 800,
                        ),
                        "en" to language(
                            title = "In the beginning",
                            seconds = 790,
                        ),
                    ),
                ),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(
                Language.PORTUGUESE_BRAZIL to null,
                Language.ENGLISH to null,
            ),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN a drawing in another version folder WHEN mapping THEN every language shows it from there`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(episodes = listOf(threeLanguageEpisode(thumbnail = "01/v3/cover.webp")))

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(
                Language.PORTUGUESE_BRAZIL to DRAWING_URL,
                Language.ENGLISH to DRAWING_URL,
                Language.SPANISH to DRAWING_URL,
            ),
            thumbnailUrls(model),
        )
        assertEquals(DRAWING_URL, model.episodes.single().drawingUrl)
    }

    @Test
    fun `GIVEN a drawing path with stray slashes and spaces WHEN mapping THEN its address has none of them`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(episodes = listOf(threeLanguageEpisode(thumbnail = " /01/v3/cover.webp/ ")))

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(setOf<String?>(DRAWING_URL), thumbnailUrls(model).values.toSet())
    }

    @Test
    fun `GIVEN a blank drawing WHEN mapping THEN each language keeps its painted thumbnail`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(episodes = listOf(threeLanguageEpisode(thumbnail = "  ")))

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(
                Language.PORTUGUESE_BRAZIL to "$MEDIA_ORIGIN/podcasts/genesis/01/v2/pt-BR/thumbnail.webp",
                Language.ENGLISH to "$MEDIA_ORIGIN/podcasts/genesis/01/v2/en/thumbnail.webp",
                Language.SPANISH to "$MEDIA_ORIGIN/podcasts/genesis/01/v2/es/thumbnail.webp",
            ),
            thumbnailUrls(model),
        )
        assertNull(model.episodes.single().drawingUrl)
    }

    @Test
    fun `GIVEN no known origin WHEN mapping an episode with a drawing THEN it has no thumbnail`() {
        // Given
        val dto = series(episodes = listOf(threeLanguageEpisode(thumbnail = "01/v3/cover.webp")))

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            mapOf(
                Language.PORTUGUESE_BRAZIL to null,
                Language.ENGLISH to null,
                Language.SPANISH to null,
            ),
            thumbnailUrls(model),
        )
    }

    @Test
    fun `GIVEN only one episode of a series drawn WHEN mapping THEN the other keeps its painted thumbnail`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                    path = "00/v1",
                    languages = mapOf(
                        "en" to language(
                            title = "Before we begin",
                            seconds = 275,
                        ),
                    ),
                ),
                threeLanguageEpisode(thumbnail = "01/v3/cover.webp"),
            ),
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(
            listOf(
                "$MEDIA_ORIGIN/podcasts/genesis/00/v1/en/thumbnail.webp",
                DRAWING_URL,
            ),
            model.episodes.map { episode -> episode.languages[Language.ENGLISH]?.thumbnailUrl },
        )
    }

    @Test
    fun `GIVEN a series with a cover and a known origin WHEN mapping THEN points the cover at the media Worker`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = emptyList(),
            cover = "/00/v1/cover.webp",
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals("$MEDIA_ORIGIN/podcasts/genesis/00/v1/cover.webp", model.coverUrl)
    }

    @Test
    fun `GIVEN a series published without a cover WHEN mapping THEN has no cover`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(episodes = emptyList())

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertEquals(null, model.coverUrl)
    }

    @Test
    fun `GIVEN a series published with a blank cover WHEN mapping THEN has no cover`() {
        // Given
        mediaOrigin.update(MEDIA_ORIGIN)
        val dto = series(
            episodes = emptyList(),
            cover = "  ",
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertNull(model.coverUrl)
    }

    @Test
    fun `GIVEN no known origin WHEN mapping a series with a cover THEN has no cover`() {
        // Given
        val dto = series(
            episodes = emptyList(),
            cover = "00/v1/cover.webp",
        )

        // When
        val model = mapper.toModel(
            bookId = BookId.GEN,
            dto = dto,
        )

        // Then
        assertNull(model.coverUrl)
    }

    private fun series(
        parts: List<SeriesPartDto> = emptyList(),
        episodes: List<SeriesEpisodeDto>,
        cover: String? = null,
    ): SeriesDto = SeriesDto(
        book = "genesis",
        parts = parts,
        episodeCount = 16,
        episodes = episodes,
        cover = cover,
    )

    private fun episode(
        number: Int,
        chapters: List<Int>?,
        languages: Map<String, SeriesEpisodeLanguageDto>,
        version: Int = 1,
        path: String? = null,
        thumbnail: String? = null,
    ): SeriesEpisodeDto = SeriesEpisodeDto(
        number = number,
        chapters = chapters,
        version = version,
        path = path,
        thumbnail = thumbnail,
        languages = languages,
    )

    // An episode corrected once, so its files sit in another version's folder than the drawing's.
    private fun threeLanguageEpisode(thumbnail: String?): SeriesEpisodeDto = episode(
        number = 1,
        chapters = null,
        version = 2,
        path = "01/v2",
        thumbnail = thumbnail,
        languages = mapOf(
            "pt-BR" to language(
                title = "No princípio",
                seconds = 800,
            ),
            "en" to language(
                title = "In the beginning",
                seconds = 790,
            ),
            "es" to language(
                title = "En el principio",
                seconds = 795,
            ),
        ),
    )

    private fun thumbnailUrls(model: EpisodeSeriesModel): Map<Language, String?> = model.episodes
        .single()
        .languages
        .mapValues { (_, details) -> details.thumbnailUrl }

    private fun language(
        title: String,
        seconds: Int,
    ): SeriesEpisodeLanguageDto = SeriesEpisodeLanguageDto(
        title = title,
        seconds = seconds,
    )

    private companion object {
        const val MEDIA_ORIGIN = "https://media.bibleplanner.app"
        const val DRAWING_URL = "$MEDIA_ORIGIN/podcasts/genesis/01/v3/cover.webp"
    }
}
