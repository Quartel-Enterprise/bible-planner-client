package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.fragment
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PhraseFragmentTest {
    private val fragment = fragment("Deus criou")

    @Test
    fun `GIVEN a range with exactly the phrase WHEN getting the active color THEN gives the color of the range`() {
        // Given
        val ranges = listOf(range("Deus criou"))

        // When
        val color = fragment.getActiveColorOrNull(ranges)

        // Then
        assertEquals(
            expected = yellow,
            actual = color,
        )
    }

    @Test
    fun `GIVEN a longer range over the phrase WHEN getting the active color THEN gives the color of the range`() {
        // Given
        val ranges = listOf(
            range(
                quote = "princípio, Deus criou os",
                color = green,
            ),
        )

        // When
        val color = fragment.getActiveColorOrNull(ranges)

        // Then
        assertEquals(
            expected = green,
            actual = color,
        )
    }

    @Test
    fun `GIVEN ranges over part of the phrase WHEN getting the active color THEN gives none`() {
        // Given
        val ranges = listOf(
            range("Deus"),
            range(
                quote = "criou",
                color = green,
            ),
        )

        // When
        val color = fragment.getActiveColorOrNull(ranges)

        // Then
        assertNull(color)
    }

    @Test
    fun `GIVEN a range at the same offsets of another verse WHEN getting the active color THEN gives none`() {
        // Given
        val ranges = listOf(
            range(
                quote = "Deus criou",
                verseNumber = 2,
            ),
        )

        // When
        val color = fragment.getActiveColorOrNull(ranges)

        // Then
        assertNull(color)
    }
}
