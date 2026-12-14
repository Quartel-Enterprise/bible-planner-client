package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ObserveActiveListeningOwnerUseCaseTest {
    private lateinit var useCase: ObserveActiveListeningOwnerUseCase

    @Test
    fun `GIVEN no session WHEN observing THEN no owner is active`() = runTest {
        // Given
        prepareScenario(
            focusOwner = null,
            hasChapterSession = false,
            hasEpisodeSession = false,
        )

        // When
        val owner = useCase().first()

        // Then
        assertNull(owner)
    }

    @Test
    fun `GIVEN both sessions and the chapter owns the audio WHEN observing THEN the chapter is active`() = runTest {
        // Given
        prepareScenario(
            focusOwner = ListeningAudioOwner.CHAPTER,
            hasChapterSession = true,
            hasEpisodeSession = true,
        )

        // When
        val owner = useCase().first()

        // Then
        assertEquals(ListeningAudioOwner.CHAPTER, owner)
    }

    @Test
    fun `GIVEN both sessions and the episode owns the audio WHEN observing THEN the episode is active`() = runTest {
        // Given
        prepareScenario(
            focusOwner = ListeningAudioOwner.EPISODE,
            hasChapterSession = true,
            hasEpisodeSession = true,
        )

        // When
        val owner = useCase().first()

        // Then
        assertEquals(ListeningAudioOwner.EPISODE, owner)
    }

    @Test
    fun `GIVEN both sessions and no owner WHEN observing THEN the episode is active`() = runTest {
        // Given
        prepareScenario(
            focusOwner = null,
            hasChapterSession = true,
            hasEpisodeSession = true,
        )

        // When
        val owner = useCase().first()

        // Then
        assertEquals(ListeningAudioOwner.EPISODE, owner)
    }

    @Test
    fun `GIVEN the owner has no session WHEN observing THEN the other session is active`() = runTest {
        // Given
        prepareScenario(
            focusOwner = ListeningAudioOwner.EPISODE,
            hasChapterSession = true,
            hasEpisodeSession = false,
        )

        // When
        val owner = useCase().first()

        // Then
        assertEquals(ListeningAudioOwner.CHAPTER, owner)
    }

    @Test
    fun `GIVEN the episode owns the audio but episodes are switched off WHEN observing THEN the chapter is active`() =
        runTest {
            // Given
            prepareScenario(
                focusOwner = ListeningAudioOwner.EPISODE,
                hasChapterSession = true,
                hasEpisodeSession = true,
                isEpisodeEnabled = false,
            )

            // When
            val owner = useCase().first()

            // Then
            assertEquals(ListeningAudioOwner.CHAPTER, owner)
        }

    @Test
    fun `GIVEN chapter listening switched off and a paused episode WHEN observing THEN the episode is active`() =
        runTest {
            // Given
            prepareScenario(
                focusOwner = ListeningAudioOwner.CHAPTER,
                hasChapterSession = true,
                hasEpisodeSession = true,
                isChapterEnabled = false,
            )

            // When
            val owner = useCase().first()

            // Then
            assertEquals(ListeningAudioOwner.EPISODE, owner)
        }

    private fun prepareScenario(
        focusOwner: ListeningAudioOwner?,
        hasChapterSession: Boolean,
        hasEpisodeSession: Boolean,
        isChapterEnabled: Boolean = true,
        isEpisodeEnabled: Boolean = true,
    ) {
        useCase = ObserveActiveListeningOwnerUseCase(
            focusOwner = flowOf(focusOwner),
            hasChapterSession = flowOf(hasChapterSession),
            hasEpisodeSession = flowOf(hasEpisodeSession),
            isChapterEnabled = flowOf(isChapterEnabled),
            isEpisodeEnabled = flowOf(isEpisodeEnabled),
        )
    }
}
