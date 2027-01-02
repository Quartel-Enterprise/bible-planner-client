package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.feature.read.fixture.listeningPlayer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class ListeningPlayerUiModelTest {
    @Test
    fun `GIVEN a player at twelve of two hundred forty seconds WHEN reading its clock texts THEN formats each time`() {
        // Given
        val player = listeningPlayer().copy(
            elapsed = 12.seconds,
            remaining = 228.seconds,
            total = 240.seconds,
        )

        // When
        val texts = listOf(player.elapsedClockText, player.remainingClockText, player.totalClockText)

        // Then
        assertEquals(listOf("0:12", "3:48", "4:00"), texts)
    }

    @Test
    fun `GIVEN no word being spoken WHEN reading the spoken word span THEN has none`() {
        // Given
        val player = listeningPlayer(spokenWord = null)

        // When
        val span = player.spokenWordSpan

        // Then
        assertNull(span)
    }

    @Test
    fun `GIVEN a verse word being spoken WHEN reading the spoken word span THEN gives its offsets in the verse`() {
        // Given
        val player = listeningPlayer(spokenWord = ListeningWordTargetModel.Verse(4..6))

        // When
        val span = player.spokenWordSpan

        // Then
        assertEquals(
            ListeningWordSpanUiModel(
                target = ListeningWordTarget.VERSE,
                start = 4,
                endExclusive = 7,
            ),
            span,
        )
    }

    @Test
    fun `GIVEN a player with its verses loaded WHEN reading if it can skip THEN only a chapter with a position can`() {
        // Given
        val players = ListeningStatusModel.entries.map { status -> listeningPlayer(status = status) }

        // When
        val skippableStatuses = players.filter { player -> player.canSkip }.map { player -> player.status }

        // Then
        assertEquals(
            setOf(
                ListeningStatusModel.PLAYING,
                ListeningStatusModel.PAUSED,
                ListeningStatusModel.INTERRUPTED,
                ListeningStatusModel.FINISHED,
            ),
            skippableStatuses.toSet(),
        )
    }

    @Test
    fun `GIVEN a player without its verses WHEN reading if it can skip THEN no status can`() {
        // Given
        val players = ListeningStatusModel.entries.map { status ->
            listeningPlayer(status = status).copy(verseCount = 0)
        }

        // When
        val skippablePlayers = players.filter { player -> player.canSkip }

        // Then
        assertTrue(skippablePlayers.isEmpty())
    }
}
