package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesEpisodeLanguageDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesPartDto
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SeriesMapperTest {
    private val mapper = SeriesMapper(EpisodeLanguageMapper())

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
                    chapters = listOf(
                        1,
                        2,
                    ),
                    version = 1,
                    languages = mapOf(
                        Language.PORTUGUESE_BRAZIL to EpisodeLanguageDetailsModel(
                            title = "No princípio",
                            durationSeconds = 800,
                        ),
                        Language.ENGLISH to EpisodeLanguageDetailsModel(
                            title = "In the beginning",
                            durationSeconds = 790,
                        ),
                        Language.SPANISH to EpisodeLanguageDetailsModel(
                            title = "En el principio",
                            durationSeconds = 795,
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
    fun `GIVEN an introduction without chapters WHEN mapping THEN its chapters are empty`() {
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
        assertEquals(emptyList(), model.episodes.single().chapters)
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

    private fun series(
        parts: List<SeriesPartDto> = emptyList(),
        episodes: List<SeriesEpisodeDto>,
    ): SeriesDto = SeriesDto(
        book = "genesis",
        parts = parts,
        episodeCount = 16,
        episodes = episodes,
    )

    private fun episode(
        number: Int,
        chapters: List<Int>?,
        languages: Map<String, SeriesEpisodeLanguageDto>,
    ): SeriesEpisodeDto = SeriesEpisodeDto(
        number = number,
        chapters = chapters,
        version = 1,
        languages = languages,
    )

    private fun language(
        title: String,
        seconds: Int,
    ): SeriesEpisodeLanguageDto = SeriesEpisodeLanguageDto(
        title = title,
        seconds = seconds,
    )
}
