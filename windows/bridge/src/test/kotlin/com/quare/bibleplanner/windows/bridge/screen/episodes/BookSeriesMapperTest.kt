package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookSeriesMapperTest {
    private val mapper = EpisodesMapper()

    @Test
    fun `GIVEN the sections without a series WHEN mapping them THEN only the hidden one takes no place`() {
        // Given
        val states = listOf(
            BookEpisodesSectionUiState.Hidden,
            BookEpisodesSectionUiState.Loading,
            BookEpisodesSectionUiState.ComingSoon,
        )

        // When
        val mapped = states.map(mapper::mapBookSeries)

        // Then
        assertEquals(
            listOf(false to false, true to false, true to true).map { (isVisible, isComingSoon) ->
                BookSeriesState(
                    isVisible = isVisible,
                    isComingSoon = isComingSoon,
                    loaded = null,
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN a series whose continue tap waits WHEN mapping its section THEN it is starting`() {
        // Given
        val state = BookEpisodesSectionUiState.Loaded(
            bookId = BookId.GEN,
            coverUrl = "https://example.com/gen.webp",
            areCoverAnimationsEnabled = true,
            episodeCount = 4,
            listenedCount = 1,
            percent = 25,
            isCompleted = false,
            continueAction = SeriesContinueUiModel(
                episodeNumber = 2,
                kind = ContinueEpisodeKind.CONTINUE,
            ),
            isContinueLoading = true,
        )

        // When
        val mapped = mapper.mapBookSeries(state)

        // Then
        assertEquals(
            BookSeriesState(
                isVisible = true,
                isComingSoon = false,
                loaded = LoadedBookSeriesState(
                    bookId = "GEN",
                    imageUrl = "https://example.com/gen.webp",
                    areCoverAnimationsEnabled = true,
                    finishedCount = 1,
                    episodeCount = 4,
                    percent = 25,
                    isFinished = false,
                    continueAction = ContinueActionState(
                        episodeNumber = 2,
                        kind = ContinueEpisodeKind.CONTINUE,
                    ),
                    isStarting = true,
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a completed series with nothing to continue WHEN mapping it THEN it is finished and not starting`() {
        // Given
        val state = BookEpisodesSectionUiState.Loaded(
            bookId = BookId.OBA,
            coverUrl = null,
            areCoverAnimationsEnabled = false,
            episodeCount = 4,
            listenedCount = 4,
            percent = 100,
            isCompleted = true,
            continueAction = null,
            isContinueLoading = false,
        )

        // When
        val loaded = mapper.mapBookSeries(state).loaded

        // Then
        assertEquals(
            LoadedBookSeriesState(
                bookId = "OBA",
                imageUrl = null,
                areCoverAnimationsEnabled = false,
                finishedCount = 4,
                episodeCount = 4,
                percent = 100,
                isFinished = true,
                continueAction = null,
                isStarting = false,
            ),
            loaded,
        )
    }

    @Test
    fun `GIVEN every event of the section WHEN mapping THEN each becomes the shared one`() {
        // Given
        val events = listOf(BookSeriesEvent.Open, BookSeriesEvent.Continue)

        // When
        val mapped = events.map(mapper::mapBookSeriesEvent)

        // Then
        assertEquals(
            listOf(
                BookEpisodesSectionUiEvent.OnCardClick,
                BookEpisodesSectionUiEvent.OnContinueClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a playback failure of the section WHEN mapping it THEN says the playback failed`() {
        // Given
        val action = BookEpisodesSectionUiAction.ShowPlaybackFailure

        // When
        val notice = mapper.mapBookSeriesAction(action)

        // Then
        assertEquals(EpisodeNotice.PlaybackFailed, notice)
    }
}
