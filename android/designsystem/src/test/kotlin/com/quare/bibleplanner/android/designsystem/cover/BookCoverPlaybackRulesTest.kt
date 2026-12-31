package com.quare.bibleplanner.android.designsystem.cover

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class BookCoverPlaybackRulesTest {
    @Test
    fun `GIVEN a finished book with its finale unseen WHEN choosing what plays THEN it is the loop`() {
        // Given
        val cover = createCover(isFinaleVisible = false)

        // When
        val segment = cover.toCoverSegment(isFinalePlaying = false)

        // Then
        assertEquals(CoverSegment.LOOP, segment)
    }

    @Test
    fun `GIVEN a finale already seen WHEN choosing what plays THEN it is the finished cover`() {
        // Given
        val cover = createCover(isFinaleVisible = true)

        // When
        val segment = cover.toCoverSegment(isFinalePlaying = false)

        // Then
        assertEquals(CoverSegment.FINISHED, segment)
    }

    @Test
    fun `GIVEN a finale already seen WHEN it plays again THEN it is the finale`() {
        // Given
        val cover = createCover(isFinaleVisible = true)

        // When
        val segment = cover.toCoverSegment(isFinalePlaying = true)

        // Then
        assertEquals(CoverSegment.FINALE, segment)
    }

    @Test
    fun `GIVEN a finale already seen WHEN the cover moves THEN it can play again`() {
        // Given
        val cover = createCover(isFinaleVisible = true)

        // When
        val canReplay = cover.canReplayFinale(
            isMoving = true,
            isFinalePlaying = false,
        )

        // Then
        assertTrue(canReplay)
    }

    @Test
    fun `GIVEN a finale still unseen WHEN the cover moves THEN nothing offers to play it`() {
        // Given
        val cover = createCover(isFinaleVisible = false)

        // When
        val canReplay = cover.canReplayFinale(
            isMoving = true,
            isFinalePlaying = false,
        )

        // Then
        assertFalse(canReplay)
    }

    @Test
    fun `GIVEN a finale already seen WHEN nothing moves or it is playing THEN it can not play again`() {
        // Given
        val cover = createCover(isFinaleVisible = true)

        // When
        val canReplayStill = cover.canReplayFinale(
            isMoving = false,
            isFinalePlaying = false,
        )
        val canReplayPlaying = cover.canReplayFinale(
            isMoving = true,
            isFinalePlaying = true,
        )

        // Then
        assertFalse(canReplayStill)
        assertFalse(canReplayPlaying)
    }

    private fun createCover(isFinaleVisible: Boolean): BookCoverPresentationModel = BookCoverPresentationModel(
        readShare = 1f,
        isCheckVisible = true,
        isFinaleVisible = isFinaleVisible,
    )
}
