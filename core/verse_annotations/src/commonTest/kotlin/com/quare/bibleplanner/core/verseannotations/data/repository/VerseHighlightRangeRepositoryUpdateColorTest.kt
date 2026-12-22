package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightDao
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeDao
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.TEXT
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.fragment
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.pink
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.row
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import com.quare.bibleplanner.core.verseannotations.fake.VerseHighlightRangeRepositoryFactory
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class VerseHighlightRangeRepositoryUpdateColorTest {
    private lateinit var repository: VerseHighlightRangeRepositoryImpl
    private lateinit var rangeDao: FakeVerseHighlightRangeDao
    private lateinit var highlightDao: FakeVerseHighlightDao

    @Test
    fun `GIVEN a verse without ranges WHEN painting a phrase THEN writes it as a pending row stamped with now`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val previous = repository.updateColor(
                fragments = listOf(fragment("Deus criou")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = setOf(pendingRow("Deus criou")),
                actual = rangeDao.rows.value.toSet(),
            )
            assertEquals(
                expected = mapOf(verseRef(1) to emptyList()),
                actual = previous.mapValues { (_, change) -> change.previousRanges },
            )
        }

    @Test
    fun `GIVEN a range of another color WHEN painting its end THEN shortens its row and returns it as it was`() =
        runTest {
            // Given
            prepareScenario(
                initialRows = listOf(
                    row(
                        quote = "Deus criou",
                        color = green.key,
                    ),
                ),
            )

            // When
            val previous = repository.updateColor(
                fragments = listOf(fragment("criou")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = setOf(
                    pendingRow(
                        quote = "Deus",
                        color = green.key,
                    ),
                    pendingRow("criou"),
                ),
                actual = rangeDao.rows.value.toSet(),
            )
            assertEquals(
                expected = mapOf(
                    verseRef(1) to listOf(
                        range(
                            quote = "Deus criou",
                            color = green,
                        ),
                    ),
                ),
                actual = previous.mapValues { (_, change) -> change.previousRanges },
            )
        }

    @Test
    fun `GIVEN a range of the same color WHEN painting the word before THEN leaves a tombstone at its old start`() =
        runTest {
            // Given
            prepareScenario(initialRows = listOf(row("criou")))

            // When
            repository.updateColor(
                fragments = listOf(fragment("Deus")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = setOf(
                    pendingRow("Deus criou"),
                    pendingRow(
                        quote = "criou",
                        color = null,
                    ),
                ),
                actual = rangeDao.rows.value.toSet(),
            )
        }

    @Test
    fun `GIVEN another range of the verse WHEN painting a phrase apart from it THEN does not mark it pending`() =
        runTest {
            // Given
            val untouched = row(
                quote = "céus",
                color = green.key,
            )
            prepareScenario(initialRows = listOf(untouched))

            // When
            repository.updateColor(
                fragments = listOf(fragment("Deus")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = setOf(untouched, pendingRow("Deus")),
                actual = rangeDao.rows.value.toSet(),
            )
        }

    @Test
    fun `GIVEN a phrase already in the color WHEN painting part of it again THEN writes and returns nothing`() =
        runTest {
            // Given
            val stored = row("Deus criou")
            prepareScenario(initialRows = listOf(stored))

            // When
            val previous = repository.updateColor(
                fragments = listOf(fragment("criou")),
                color = yellow,
            )

            // Then
            assertTrue(previous.isEmpty())
            assertEquals(
                expected = listOf(stored),
                actual = rangeDao.rows.value,
            )
            assertEquals(
                expected = 0,
                actual = rangeDao.upsertCalls,
            )
        }

    @Test
    fun `GIVEN a range WHEN clearing it THEN leaves a pending tombstone with its quote and end`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(row("Deus criou")))

        // When
        val previous = repository.updateColor(
            fragments = listOf(fragment("Deus criou")),
            color = null,
        )

        // Then
        assertEquals(
            expected = listOf(
                pendingRow(
                    quote = "Deus criou",
                    color = null,
                ),
            ),
            actual = rangeDao.rows.value,
        )
        assertEquals(
            expected = mapOf(verseRef(1) to listOf(range("Deus criou"))),
            actual = previous.mapValues { (_, change) -> change.previousRanges },
        )
    }

    @Test
    fun `GIVEN a range WHEN clearing its first word THEN moves the row to the start of what is left`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(row("Deus criou")))

        // When
        repository.updateColor(
            fragments = listOf(fragment("Deus")),
            color = null,
        )

        // Then
        assertEquals(
            expected = setOf(
                pendingRow(
                    quote = "Deus criou",
                    color = null,
                ),
                pendingRow("criou"),
            ),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    @Test
    fun `GIVEN a phrase across verses WHEN only one of them changes THEN returns just that verse`() = runTest {
        // Given
        prepareScenario(
            initialRows = listOf(row("Deus")),
            initialTexts = mapOf(
                verseRef(1) to TEXT,
                verseRef(2) to TEXT,
            ),
        )

        // When
        val previous = repository.updateColor(
            fragments = listOf(
                fragment("Deus"),
                fragment(
                    quote = "criou",
                    verseNumber = 2,
                ),
            ),
            color = yellow,
        )

        // Then
        assertEquals(
            expected = mapOf(verseRef(2) to emptyList()),
            actual = previous.mapValues { (_, change) -> change.previousRanges },
        )
    }

    @Test
    fun `GIVEN overlapping rows of two devices WHEN painting a phrase THEN no stored range overlaps another`() =
        runTest {
            // Given
            prepareScenario(
                initialRows = listOf(
                    row(
                        quote = "Deus criou os",
                        color = green.key,
                    ),
                    row(
                        quote = "criou os céus",
                        color = pink.key,
                        updatedAt = 200L,
                    ),
                ),
            )

            // When
            repository.updateColor(
                fragments = listOf(fragment("céus e a terra")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = listOf(
                    "Deus" to green.key,
                    "criou os" to pink.key,
                    "céus e a terra" to yellow.key,
                ),
                actual = rangeDao.rows.value
                    .sortedBy(VerseHighlightRangeRow::startOffset)
                    .map { it.quote to it.color },
            )
        }

    @Test
    fun `GIVEN a verse text that changed since the selection WHEN painting the phrase THEN changes nothing`() =
        runTest {
            // Given
            prepareScenario(initialTexts = mapOf(verseRef(1) to "No começo, Deus criou os céus e a terra."))

            // When
            val previous = repository.updateColor(
                fragments = listOf(fragment("Deus")),
                color = yellow,
            )

            // Then
            assertTrue(previous.isEmpty())
            assertTrue(rangeDao.rows.value.isEmpty())
        }

    @Test
    fun `GIVEN a range the text no longer holds WHEN painting a phrase THEN keeps its color on the whole verse`() =
        runTest {
            // Given
            // Starts where the painted phrase does, so its row is the one the new range takes.
            val displaced = displacedRow()
            prepareScenario(initialRows = listOf(displaced))

            // When
            repository.updateColor(
                fragments = listOf(fragment("Deus")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = listOf(
                    verseHighlightEntity(
                        color = green.key,
                        updatedAt = NOW,
                        isPendingSync = true,
                    ),
                ),
                actual = highlightDao.rows.value,
            )
            assertEquals(
                expected = listOf(pendingRow("Deus")),
                actual = rangeDao.rows.value,
            )
        }

    @Test
    fun `GIVEN a displaced range apart from the phrase WHEN painting the phrase THEN leaves its tombstone`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(displacedRow()))

        // When
        repository.updateColor(
            fragments = listOf(fragment("terra")),
            color = yellow,
        )

        // Then
        assertEquals(
            expected = setOf(
                displacedRow().copy(
                    color = null,
                    updatedAtEpochMillis = NOW,
                    isPendingSync = true,
                ),
                pendingRow("terra"),
            ),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    @Test
    fun `GIVEN a displaced range on a verse with its own color WHEN painting a phrase THEN keeps the own color`() =
        runTest {
            // Given
            val ownHighlight = verseHighlightEntity(color = pink.key)
            prepareScenario(
                initialRows = listOf(displacedRow()),
                initialHighlights = listOf(ownHighlight),
            )

            // When
            repository.updateColor(
                fragments = listOf(fragment("terra")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = listOf(ownHighlight),
                actual = highlightDao.rows.value,
            )
        }

    @Test
    fun `GIVEN a displaced range on a verse whose color was removed WHEN painting a phrase THEN colors the verse`() =
        runTest {
            // Given
            prepareScenario(
                initialRows = listOf(displacedRow()),
                initialHighlights = listOf(verseHighlightEntity(color = null)),
            )

            // When
            repository.updateColor(
                fragments = listOf(fragment("terra")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = green.key,
                actual = highlightDao.rows.value
                    .single()
                    .color,
            )
        }

    @Test
    fun `GIVEN a displaced range on a verse with an unknown color WHEN painting a phrase THEN keeps both`() = runTest {
        // Given
        val unknownHighlight = verseHighlightEntity(color = UNKNOWN_COLOR)
        prepareScenario(
            initialRows = listOf(displacedRow()),
            initialHighlights = listOf(unknownHighlight),
        )

        // When
        repository.updateColor(
            fragments = listOf(fragment("terra")),
            color = yellow,
        )

        // Then
        assertEquals(
            expected = listOf(unknownHighlight),
            actual = highlightDao.rows.value,
        )
        assertEquals(
            expected = setOf(displacedRow(), pendingRow("terra")),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    @Test
    fun `GIVEN two phrases of the same verse WHEN painting them together THEN keeps both and the ranges before`() =
        runTest {
            // Given
            val before = row(
                quote = "criou os céus",
                color = green.key,
            )
            prepareScenario(initialRows = listOf(before))

            // When
            val previous = repository.updateColor(
                fragments = listOf(fragment("criou"), fragment("terra")),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = setOf(
                    pendingRow("criou"),
                    pendingRow(
                        quote = "os céus",
                        color = green.key,
                    ),
                    pendingRow("terra"),
                ),
                actual = rangeDao.rows.value.toSet(),
            )
            assertEquals(
                expected = mapOf(
                    verseRef(1) to listOf(
                        range(
                            quote = "criou os céus",
                            color = green,
                        ),
                    ),
                ),
                actual = previous.mapValues { (_, change) -> change.previousRanges },
            )
        }

    @Test
    fun `GIVEN a range in a color this version does not know WHEN clearing over it THEN keeps its row`() = runTest {
        // Given
        val unknown = row(
            quote = "criou",
            color = UNKNOWN_COLOR,
        )
        prepareScenario(initialRows = listOf(unknown, row("Deus")))

        // When
        repository.updateColor(
            fragments = listOf(fragment("Deus criou os")),
            color = null,
        )

        // Then
        assertEquals(
            expected = setOf(
                unknown,
                pendingRow(
                    quote = "Deus",
                    color = null,
                ),
            ),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    // Written over a text that had another word where TEXT has "Deus".
    private fun displacedRow(): VerseHighlightRangeRow = row(
        quote = "Deus",
        color = green.key,
    ).copy(quote = "Reis")

    private fun pendingRow(
        quote: String,
        color: String? = yellow.key,
    ): VerseHighlightRangeRow = row(
        quote = quote,
        color = color,
        updatedAt = NOW,
        isPendingSync = true,
    )

    private fun verseHighlightEntity(
        color: String?,
        updatedAt: Long = 100L,
        isPendingSync: Boolean = false,
    ): VerseHighlightEntity = VerseHighlightEntity(
        bibleVersionId = "ACF",
        bookId = "GEN",
        chapterNumber = 1,
        verseNumber = 1,
        startOffset = VerseHighlightEntity.WHOLE_VERSE,
        endOffset = null,
        color = color,
        quote = null,
        updatedAtEpochMillis = updatedAt,
        isPendingSync = isPendingSync,
    )

    private fun prepareScenario(
        initialRows: List<VerseHighlightRangeRow> = emptyList(),
        initialTexts: Map<VerseRef, String> = mapOf(verseRef(1) to TEXT),
        initialHighlights: List<VerseHighlightEntity> = emptyList(),
    ) {
        rangeDao = FakeVerseHighlightRangeDao(
            initialRows = initialRows,
            initialTexts = initialTexts,
        )
        highlightDao = FakeVerseHighlightDao(initialRows = initialHighlights)
        repository = VerseHighlightRangeRepositoryFactory(
            rangeDao = rangeDao,
            highlightDao = highlightDao,
        ).create(NOW)
    }

    private companion object {
        const val NOW = 5_000L
        const val UNKNOWN_COLOR = "gradient-1"
    }
}
