package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeModel
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SeriesContinueMapperTest {
    @Test
    fun `GIVEN an episode to continue WHEN mapping THEN keeps its number and kind`() {
        // Given
        val continueEpisode = ContinueEpisodeModel(
            bookId = BookId.GEN,
            episode = episode(4),
            kind = ContinueEpisodeKind.CONTINUE,
            language = Language.ENGLISH,
        )

        // When
        val uiModel = continueEpisode.toSeriesContinueUiModel()

        // Then
        assertEquals(
            SeriesContinueUiModel(
                episodeNumber = 4,
                kind = ContinueEpisodeKind.CONTINUE,
            ),
            uiModel,
        )
    }
}
