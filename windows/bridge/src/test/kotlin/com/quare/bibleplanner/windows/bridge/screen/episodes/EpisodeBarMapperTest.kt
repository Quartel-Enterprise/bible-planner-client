package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeBarMapperTest {
    private val mapper = EpisodesMapper()
    private val player = EpisodeMiniPlayerUiModel(
        bookId = BookId.GEN,
        episodeNumber = 1,
        title = "The creation",
        seriesTitle = "Genesis",
        scenes = emptyList(),
        isAudioOnly = false,
        thumbnailUrl = null,
        status = EpisodePlayerStatus.PLAYING,
        progress = 0.125f,
    )

    @Test
    fun `GIVEN no episode playing WHEN mapping the bar THEN there is none`() {
        // Given
        val state = createState(player = null)

        // When
        val bar = mapper.mapBar(state)

        // Then
        assertEquals(EpisodeBarState(playing = null), bar)
    }

    @Test
    fun `GIVEN a playing episode WHEN mapping the bar THEN has its names and status`() {
        // Given
        val state = createState(player = player)

        // When
        val bar = mapper.mapBar(state)

        // Then
        assertEquals(
            EpisodeBarState(
                playing = EpisodePlayingState(
                    title = "The creation",
                    seriesTitle = "Genesis",
                    episodeNumber = 1,
                    status = EpisodePlayerStatus.PLAYING,
                    percent = 12.5f,
                ),
            ),
            bar,
        )
    }

    @Test
    fun `GIVEN progresses from start to end WHEN mapping the bar THEN the percents have one decimal`() {
        // Given
        val states = listOf(0f, 0.12345f, 0.33333f, 0.66666f, 1f).map { progress ->
            createState(player = player.copy(progress = progress))
        }

        // When
        val percents = states.map { state -> mapper.mapBar(state).playing?.percent }

        // Then
        assertEquals(listOf<Float?>(0f, 12.3f, 33.3f, 66.7f, 100f), percents)
    }

    @Test
    fun `GIVEN an episode that can not load WHEN mapping the bar THEN has no percent`() {
        // Given
        val state = createState(
            player = player.copy(
                status = EpisodePlayerStatus.FAILED,
                progress = null,
            ),
        )

        // When
        val playing = mapper.mapBar(state).playing

        // Then
        assertEquals(EpisodePlayerStatus.FAILED, playing?.status)
        assertNull(playing?.percent)
    }

    @Test
    fun `GIVEN every event of the bar WHEN mapping THEN each becomes the shared one`() {
        // Given
        val events = listOf(EpisodeBarEvent.Open, EpisodeBarEvent.PlayPause, EpisodeBarEvent.Close)

        // When
        val mapped = events.map(mapper::mapBarEvent)

        // Then
        assertEquals(
            listOf(
                EpisodeMiniPlayerUiEvent.OnClick,
                EpisodeMiniPlayerUiEvent.OnPlayPauseClick,
                EpisodeMiniPlayerUiEvent.OnCloseClick,
            ),
            mapped,
        )
    }

    private fun createState(player: EpisodeMiniPlayerUiModel?): EpisodeMiniPlayerUiState = EpisodeMiniPlayerUiState(
        player = player,
        placement = EpisodeMiniPlayerPlacement(
            corner = EpisodeMiniPlayerCorner.entries.first(),
            isDocked = false,
        ),
    )
}
