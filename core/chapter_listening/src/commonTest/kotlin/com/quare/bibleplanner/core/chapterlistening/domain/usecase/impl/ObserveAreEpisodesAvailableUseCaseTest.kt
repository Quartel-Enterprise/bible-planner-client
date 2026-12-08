package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration

internal class ObserveAreEpisodesAvailableUseCaseTest {
    private lateinit var useCase: ObserveAreEpisodesAvailableUseCase

    @Test
    fun `GIVEN a player that streams and the flag on WHEN observing THEN episodes are available`() = runTest {
        // Given
        prepareScenario(
            isSupported = true,
            flagValues = listOf(true),
        )

        // When
        val values = useCase().toList()

        // Then
        assertEquals(listOf(true), values)
    }

    @Test
    fun `GIVEN a player that streams WHEN the flag changes THEN follows the flag`() = runTest {
        // Given
        prepareScenario(
            isSupported = true,
            flagValues = listOf(
                false,
                true,
            ),
        )

        // When
        val values = useCase().toList()

        // Then
        assertEquals(
            listOf(
                false,
                true,
            ),
            values,
        )
    }

    @Test
    fun `GIVEN a player that cannot stream and the flag on WHEN observing THEN episodes are not available`() = runTest {
        // Given
        prepareScenario(
            isSupported = false,
            flagValues = listOf(true),
        )

        // When
        val values = useCase().toList()

        // Then
        assertEquals(listOf(false), values)
    }

    @Test
    fun `GIVEN a platform whose Episodes screens are pending WHEN observing THEN episodes are not available`() =
        runTest {
            // Given
            prepareScenario(
                isSupported = true,
                flagValues = listOf(true),
                areEpisodeScreensPending = true,
            )

            // When
            val values = useCase().toList()

            // Then
            assertEquals(listOf(false), values)
        }

    private fun prepareScenario(
        isSupported: Boolean,
        flagValues: List<Boolean>,
        areEpisodeScreensPending: Boolean = false,
    ) {
        useCase = ObserveAreEpisodesAvailableUseCase(
            observeIsEpisodesEnabled = { flowOf(*flagValues.toTypedArray()) },
            episodePlaybackController = UnusedEpisodePlaybackController(isSupported),
            areEpisodeScreensPending = areEpisodeScreensPending,
        )
    }
}

private class UnusedEpisodePlaybackController(
    override val isSupported: Boolean,
) : EpisodePlaybackController {
    override val state: StateFlow<EpisodePlaybackStateModel> get() = error("unused")
    override val events: Flow<ChapterListeningEventModel> get() = error("unused")
    override val currentPosition: Duration get() = error("unused")

    override fun startEpisode(request: EpisodePlaybackRequestModel) = error("unused")

    override fun togglePlayPause() = error("unused")

    override fun seekTo(position: Duration) = error("unused")

    override fun skipForward() = error("unused")

    override fun skipBackward() = error("unused")

    override fun setSpeed(speed: Float) = error("unused")

    override fun setSleepTimer(option: ListeningSleepTimerOption) = error("unused")

    override fun stop() = error("unused")
}
