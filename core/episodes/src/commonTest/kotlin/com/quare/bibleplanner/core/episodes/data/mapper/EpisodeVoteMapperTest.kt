package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeVoteMapperTest {
    private val mapper = EpisodeVoteMapper()

    @Test
    fun `GIVEN a like WHEN mapping to the stored value THEN returns like`() {
        // Given
        val vote = EpisodeVoteModel.LIKE

        // When
        val value = mapper.toValue(vote)

        // Then
        assertEquals("like", value)
    }

    @Test
    fun `GIVEN a dislike WHEN mapping to the stored value THEN returns dislike`() {
        // Given
        val vote = EpisodeVoteModel.DISLIKE

        // When
        val value = mapper.toValue(vote)

        // Then
        assertEquals("dislike", value)
    }

    @Test
    fun `GIVEN every vote WHEN mapping to the stored value and back THEN returns the same vote`() {
        // Given
        val votes = EpisodeVoteModel.entries

        // When
        val roundTripped = votes.map { vote -> mapper.fromValueOrNull(mapper.toValue(vote)) }

        // Then
        assertEquals(votes, roundTripped)
    }

    @Test
    fun `GIVEN a value the app does not know WHEN mapping from it THEN returns null`() {
        // Given
        val value = "love"

        // When
        val vote = mapper.fromValueOrNull(value)

        // Then
        assertNull(vote)
    }
}
