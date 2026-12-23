package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.part
import com.quare.bibleplanner.core.episodes.testing.series
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartGroupModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePartGrouperTest {
    private val grouper = EpisodePartGrouper()
    private val creation = part(
        title = "A criacao",
        firstEpisode = 1,
        lastEpisode = 2,
    )
    private val patriarchs = part(
        title = "Os patriarcas",
        firstEpisode = 3,
        lastEpisode = 4,
    )

    @Test
    fun `GIVEN an introduction and two parts WHEN grouping in Portuguese THEN names the parts after it`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = (0..4).map(::episode),
            parts = listOf(creation, patriarchs),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Introduction,
                    episodes = listOf(episode(0)),
                ),
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Named("A criacao"),
                    episodes = listOf(episode(1), episode(2)),
                ),
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Named("Os patriarcas"),
                    episodes = listOf(episode(3), episode(4)),
                ),
            ),
            groups,
        )
    }

    @Test
    fun `GIVEN overlapping parts and a repeated episode WHEN grouping THEN lists each episode once`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(1), episode(2), episode(2), episode(3)),
            parts = listOf(
                part(
                    title = "A criacao",
                    firstEpisode = 1,
                    lastEpisode = 2,
                ),
                part(
                    title = "Os patriarcas",
                    firstEpisode = 2,
                    lastEpisode = 3,
                ),
            ),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(1, 2, 3),
            groups.flatMap { group -> group.episodes.map { episode -> episode.number } },
        )
    }

    @Test
    fun `GIVEN parts WHEN grouping in English THEN titles each part by its episode range`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = (1..4).map(::episode),
            parts = listOf(creation, patriarchs),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.ENGLISH,
        )

        // Then
        assertEquals(
            listOf<EpisodePartTitleModel>(
                EpisodePartTitleModel.Range(
                    firstEpisode = 1,
                    lastEpisode = 2,
                ),
                EpisodePartTitleModel.Range(
                    firstEpisode = 3,
                    lastEpisode = 4,
                ),
            ),
            groups.map(EpisodePartGroupModel::title),
        )
    }

    @Test
    fun `GIVEN parts WHEN grouping in Spanish THEN titles each part by its episode range`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = (1..2).map(::episode),
            parts = listOf(creation),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.SPANISH,
        )

        // Then
        assertEquals(
            listOf<EpisodePartTitleModel>(
                EpisodePartTitleModel.Range(
                    firstEpisode = 1,
                    lastEpisode = 2,
                ),
            ),
            groups.map(EpisodePartGroupModel::title),
        )
    }

    @Test
    fun `GIVEN an episode outside every part WHEN grouping THEN puts it in the introduction`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1), episode(9)),
            parts = listOf(creation),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.ENGLISH,
        )

        // Then
        assertEquals(
            EpisodePartGroupModel(
                title = EpisodePartTitleModel.Introduction,
                episodes = listOf(episode(0), episode(9)),
            ),
            groups.first(),
        )
    }

    @Test
    fun `GIVEN a part that starts at episode zero WHEN grouping THEN still puts episode zero in the introduction`() {
        // Given
        val opening = part(
            title = "Abertura",
            firstEpisode = 0,
            lastEpisode = 1,
        )
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
            parts = listOf(opening),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Introduction,
                    episodes = listOf(episode(0)),
                ),
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Named("Abertura"),
                    episodes = listOf(episode(1)),
                ),
            ),
            groups,
        )
    }

    @Test
    fun `GIVEN a part with no published episode WHEN grouping THEN leaves it out`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(1), episode(2)),
            parts = listOf(creation, patriarchs),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Named("A criacao"),
                    episodes = listOf(episode(1), episode(2)),
                ),
            ),
            groups,
        )
    }

    @Test
    fun `GIVEN parts and episodes out of order WHEN grouping THEN orders parts and episodes by number`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(episode(4), episode(2), episode(3), episode(1), episode(0)),
            parts = listOf(patriarchs, creation),
        )

        // When
        val groups = grouper.buildGroups(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            listOf(
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Introduction,
                    episodes = listOf(episode(0)),
                ),
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Named("A criacao"),
                    episodes = listOf(episode(1), episode(2)),
                ),
                EpisodePartGroupModel(
                    title = EpisodePartTitleModel.Named("Os patriarcas"),
                    episodes = listOf(episode(3), episode(4)),
                ),
            ),
            groups,
        )
    }
}
