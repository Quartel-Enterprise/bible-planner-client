package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ListeningSpeedTest {
    @Test
    fun `GIVEN the speeds already saved by chapter listening WHEN normalizing THEN keeps each one unchanged`() {
        // Given
        val legacySpeeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

        // When
        val normalized = legacySpeeds.map(ListeningSpeed::normalize)

        // Then
        assertEquals(legacySpeeds, normalized)
    }

    @Test
    fun `GIVEN the bounds of the range WHEN normalizing THEN keeps them`() {
        // Given
        val bounds = listOf(0.25f, 2f)

        // When
        val normalized = bounds.map(ListeningSpeed::normalize)

        // Then
        assertEquals(listOf(ListeningSpeed.MIN, ListeningSpeed.MAX), normalized)
    }

    @Test
    fun `GIVEN speeds below the range WHEN normalizing THEN clamps them to the slowest speed`() {
        // Given
        val speeds = listOf(0.24f, 0.1f, 0f, -1f, Float.NEGATIVE_INFINITY)

        // When
        val normalized = speeds.map(ListeningSpeed::normalize)

        // Then
        assertEquals(List(speeds.size) { 0.25f }, normalized)
    }

    @Test
    fun `GIVEN speeds above the range WHEN normalizing THEN clamps them to the fastest speed`() {
        // Given
        val speeds = listOf(2.01f, 3f, 10f, Float.POSITIVE_INFINITY)

        // When
        val normalized = speeds.map(ListeningSpeed::normalize)

        // Then
        assertEquals(List(speeds.size) { 2f }, normalized)
    }

    @Test
    fun `GIVEN NaN WHEN normalizing THEN reads as the default speed`() {
        // Given
        val speed = Float.NaN

        // When
        val normalized = ListeningSpeed.normalize(speed)

        // Then
        assertEquals(ChapterListeningSettingsModel.DEFAULT_SPEED, normalized)
    }

    @Test
    fun `GIVEN a speed just under half a step above a step WHEN normalizing THEN rounds down to that step`() {
        // Given
        val speed = 1.024f

        // When
        val normalized = ListeningSpeed.normalize(speed)

        // Then
        assertEquals(1f, normalized)
    }

    @Test
    fun `GIVEN a speed just over half a step above a step WHEN normalizing THEN rounds up to the next step`() {
        // Given
        val speed = 1.026f

        // When
        val normalized = ListeningSpeed.normalize(speed)

        // Then
        assertEquals(1.05f, normalized)
    }

    @Test
    fun `GIVEN off step speeds WHEN normalizing THEN gives the exact float of the nearest step`() {
        // Given
        val speeds = listOf(1.33f, 1.4499f, 0.3499f, 1.951f)

        // When
        val normalized = speeds.map(ListeningSpeed::normalize)

        // Then
        assertEquals(listOf(1.35f, 1.45f, 0.35f, 1.95f), normalized)
    }

    @Test
    fun `GIVEN normal speed WHEN asking for a slower one THEN gives the step below`() {
        // Given
        val speed = 1f

        // When
        val slower = ListeningSpeed.slowerOrNull(speed)

        // Then
        assertEquals(0.95f, slower)
    }

    @Test
    fun `GIVEN the step above the slowest WHEN asking for a slower one THEN gives the slowest speed`() {
        // Given
        val speed = 0.3f

        // When
        val slower = ListeningSpeed.slowerOrNull(speed)

        // Then
        assertEquals(0.25f, slower)
    }

    @Test
    fun `GIVEN the slowest speed WHEN asking for a slower one THEN gives none`() {
        // Given
        val speed = ListeningSpeed.MIN

        // When
        val slower = ListeningSpeed.slowerOrNull(speed)

        // Then
        assertNull(slower)
    }

    @Test
    fun `GIVEN a speed below the range WHEN asking for a slower one THEN gives none`() {
        // Given
        val speed = 0.1f

        // When
        val slower = ListeningSpeed.slowerOrNull(speed)

        // Then
        assertNull(slower)
    }

    @Test
    fun `GIVEN an off step speed WHEN asking for a slower one THEN steps from its normalized speed`() {
        // Given
        val speed = 1.02f

        // When
        val slower = ListeningSpeed.slowerOrNull(speed)

        // Then
        assertEquals(0.95f, slower)
    }

    @Test
    fun `GIVEN normal speed WHEN asking for a faster one THEN gives the step above`() {
        // Given
        val speed = 1f

        // When
        val faster = ListeningSpeed.fasterOrNull(speed)

        // Then
        assertEquals(1.05f, faster)
    }

    @Test
    fun `GIVEN a step WHEN asking for a faster one THEN gives the exact float of the next step`() {
        // Given
        val speed = 1.4f

        // When
        val faster = ListeningSpeed.fasterOrNull(speed)

        // Then
        assertEquals(1.45f, faster)
    }

    @Test
    fun `GIVEN the step below the fastest WHEN asking for a faster one THEN gives the fastest speed`() {
        // Given
        val speed = 1.95f

        // When
        val faster = ListeningSpeed.fasterOrNull(speed)

        // Then
        assertEquals(2f, faster)
    }

    @Test
    fun `GIVEN the fastest speed WHEN asking for a faster one THEN gives none`() {
        // Given
        val speed = ListeningSpeed.MAX

        // When
        val faster = ListeningSpeed.fasterOrNull(speed)

        // Then
        assertNull(faster)
    }

    @Test
    fun `GIVEN a speed above the range WHEN asking for a faster one THEN gives none`() {
        // Given
        val speed = 3f

        // When
        val faster = ListeningSpeed.fasterOrNull(speed)

        // Then
        assertNull(faster)
    }

    @Test
    fun `GIVEN an off step speed WHEN asking for a faster one THEN steps from its normalized speed`() {
        // Given
        val speed = 1.02f

        // When
        val faster = ListeningSpeed.fasterOrNull(speed)

        // Then
        assertEquals(1.05f, faster)
    }

    @Test
    fun `GIVEN the slowest speed WHEN stepping faster to the end THEN visits every step up to the fastest`() {
        // Given
        val expected = (25..200 step 5).map { hundredths -> hundredths / 100f }

        // When
        val visited = generateSequence(ListeningSpeed.MIN, ListeningSpeed::fasterOrNull).toList()

        // Then
        assertEquals(expected, visited)
    }

    @Test
    fun `GIVEN the fastest speed WHEN stepping slower to the end THEN visits every step down to the slowest`() {
        // Given
        val expected = (200 downTo 25 step 5).map { hundredths -> hundredths / 100f }

        // When
        val visited = generateSequence(ListeningSpeed.MAX, ListeningSpeed::slowerOrNull).toList()

        // Then
        assertEquals(expected, visited)
    }

    @Test
    fun `GIVEN speeds that a Float cannot hold exactly WHEN reading them as a Double THEN gives the exact step`() {
        // Given
        val speeds = listOf(1.35f, 0.3f, 1.33f, 3f)

        // When
        val doubles = speeds.map(ListeningSpeed::toExactDouble)

        // Then
        assertEquals(listOf(1.35, 0.3, 1.35, 2.0), doubles)
    }
}
