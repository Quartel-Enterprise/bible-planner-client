package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.TEXT
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.pink
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import kotlin.test.Test
import kotlin.test.assertEquals

internal class HighlightRangePainterTest {
    private val painter = HighlightRangePainter()

    @Test
    fun `GIVEN a verse without ranges WHEN painting a phrase THEN adds it alone`() {
        // Given
        val ranges = emptyList<Pair<String, HighlightColor>>()

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "Deus criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("Deus criou" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of another color WHEN painting its last word THEN leaves it the words before`() {
        // Given
        val ranges = listOf("Deus criou" to green)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou os" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus" to green,
                "criou os" to yellow,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of another color WHEN painting its first word THEN leaves it the words after`() {
        // Given
        val ranges = listOf("Deus criou" to green)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "Deus" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus" to yellow,
                "criou" to green,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of another color WHEN painting a word in its middle THEN leaves it as two ranges`() {
        // Given
        val ranges = listOf("Deus criou os céus" to green)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus" to green,
                "criou" to yellow,
                "os céus" to green,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range cut right after a comma WHEN painting the rest THEN leaves the comma out of what is left`() {
        // Given
        val ranges = listOf("princípio, Deus" to green)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "Deus" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "princípio" to green,
                "Deus" to yellow,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of another color WHEN painting a phrase that wholly covers it THEN removes it`() {
        // Given
        val ranges = listOf("criou" to green)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "Deus criou os" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("Deus criou os" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of the same color WHEN painting a phrase that overlaps it THEN merges them into one`() {
        // Given
        val ranges = listOf("Deus criou" to yellow)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou os" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("Deus criou os" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of the same color WHEN painting a phrase inside it THEN keeps the whole range`() {
        // Given
        val ranges = listOf("Deus criou os" to yellow)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("Deus criou os" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of the same color WHEN painting the next word after a space THEN merges them into one`() {
        // Given
        val ranges = listOf("Deus" to yellow)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("Deus criou" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of the same color WHEN painting the word before a comma THEN merges them into one`() {
        // Given
        val ranges = listOf("Deus" to yellow)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "princípio" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("princípio, Deus" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of the same color WHEN painting a phrase one word away THEN keeps them apart`() {
        // Given
        val ranges = listOf("Deus" to yellow)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "os céus" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus" to yellow,
                "os céus" to yellow,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range of another color WHEN painting the next word THEN keeps them apart`() {
        // Given
        val ranges = listOf("Deus" to green)

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus" to green,
                "criou" to yellow,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN two ranges of the same color WHEN painting the word between them THEN joins the three into one`() {
        // Given
        val ranges = listOf(
            "Deus" to yellow,
            "os céus" to yellow,
        )

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf("Deus criou os céus" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a neighbor of each color WHEN painting between them THEN merges with one and cuts the other`() {
        // Given
        val ranges = listOf(
            "Deus" to yellow,
            "criou os" to green,
        )

        // When
        val result = getPainted(
            ranges = ranges,
            painted = "criou" to yellow,
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus criou" to yellow,
                "os" to green,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range WHEN erasing a word in its middle THEN leaves both ends trimmed at the word`() {
        // Given
        val ranges = listOf("princípio, Deus criou" to yellow)

        // When
        val result = getErased(
            ranges = ranges,
            erasedQuote = "Deus",
        )

        // Then
        assertEquals(
            expected = listOf(
                "princípio" to yellow,
                "criou" to yellow,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range WHEN erasing a phrase that wholly covers it THEN leaves nothing`() {
        // Given
        val ranges = listOf("criou" to yellow)

        // When
        val result = getErased(
            ranges = ranges,
            erasedQuote = "Deus criou os",
        )

        // Then
        assertEquals(
            expected = emptyList(),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a range WHEN erasing the word beside it THEN leaves it as it was`() {
        // Given
        val ranges = listOf("Deus" to yellow)

        // When
        val result = getErased(
            ranges = ranges,
            erasedQuote = "criou",
        )

        // Then
        assertEquals(
            expected = listOf("Deus" to yellow).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN ranges of two colors WHEN erasing across both THEN takes its part from each`() {
        // Given
        val ranges = listOf(
            "Deus criou" to yellow,
            "os céus" to green,
        )

        // When
        val result = getErased(
            ranges = ranges,
            erasedQuote = "criou os",
        )

        // Then
        assertEquals(
            expected = listOf(
                "Deus" to yellow,
                "céus" to green,
            ).map { it.toRange() },
            actual = result,
        )
    }

    @Test
    fun `GIVEN ranges of different ages that overlap WHEN resolving them THEN the newest wins the overlap`() {
        // Given
        val older = range(
            quote = "Deus criou",
            color = green,
            updatedAt = 1L,
        )
        val newer = range(
            quote = "criou os",
            updatedAt = 2L,
        )

        // When
        val resolved = painter.resolveOverlaps(
            text = TEXT,
            ranges = listOf(older, newer),
        )

        // Then
        assertEquals(
            expected = listOf(
                range(
                    quote = "Deus",
                    color = green,
                    updatedAt = 1L,
                ),
                newer,
            ),
            actual = resolved,
        )
    }

    @Test
    fun `GIVEN overlapping ranges WHEN resolving them in any order THEN gives the same ranges without overlaps`() {
        // Given
        val first = range(
            quote = "Deus criou os",
            color = green,
            updatedAt = 1L,
        )
        val second = range(
            quote = "criou os céus",
            updatedAt = 2L,
        )
        // As old as the second one, so only a tie break decides between them.
        val third = range(
            quote = "os céus e a terra",
            color = pink,
            updatedAt = 2L,
        )
        val orders = listOf(
            listOf(first, second, third),
            listOf(first, third, second),
            listOf(second, first, third),
            listOf(second, third, first),
            listOf(third, first, second),
            listOf(third, second, first),
        )

        // When
        val resolved = orders.map { ranges ->
            painter.resolveOverlaps(
                text = TEXT,
                ranges = ranges,
            )
        }

        // Then
        assertEquals(
            expected = 1,
            actual = resolved.distinct().size,
        )
        assertEquals(
            expected = emptyList(),
            actual = resolved.first().zipWithNext().filter { (previous, next) ->
                previous.endOffset > next.startOffset
            },
        )
    }

    @Test
    fun `GIVEN overlapping ranges of one color WHEN resolving them THEN merges them with the newest time`() {
        // Given
        val ranges = listOf(
            range(
                quote = "criou os",
                updatedAt = 7L,
            ),
            range(
                quote = "Deus criou",
                updatedAt = 9L,
            ),
        )

        // When
        val resolved = painter.resolveOverlaps(
            text = TEXT,
            ranges = ranges,
        )

        // Then
        assertEquals(
            expected = listOf(
                range(
                    quote = "Deus criou os",
                    updatedAt = 9L,
                ),
            ),
            actual = resolved,
        )
    }

    private fun getPainted(
        ranges: List<Pair<String, HighlightColor>>,
        painted: Pair<String, HighlightColor>,
    ): List<VerseHighlightRange> = painter.getPainted(
        text = TEXT,
        ranges = ranges.map { it.toRange() },
        painted = painted.toRange(),
    )

    private fun getErased(
        ranges: List<Pair<String, HighlightColor>>,
        erasedQuote: String,
    ): List<VerseHighlightRange> {
        val startOffset = TEXT.indexOf(erasedQuote)
        return painter.getErased(
            text = TEXT,
            ranges = ranges.map { it.toRange() },
            startOffset = startOffset,
            endOffset = startOffset + erasedQuote.length,
        )
    }

    private fun Pair<String, HighlightColor>.toRange(): VerseHighlightRange = range(
        quote = first,
        color = second,
    )
}
