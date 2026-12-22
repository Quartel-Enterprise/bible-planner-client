package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightDao
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeDao
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.TEXT
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.chapter
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.fragment
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.row
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import com.quare.bibleplanner.core.verseannotations.fake.VerseHighlightRangeRepositoryFactory
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseHighlightRangeRepositoryRemoveAndRestoreTest {
    private lateinit var repository: VerseHighlightRangeRepositoryImpl
    private lateinit var rangeDao: FakeVerseHighlightRangeDao

    @Test
    fun `GIVEN an edit that cut a range in two WHEN restoring it THEN brings the range back as a pending row`() =
        runTest {
            // Given
            prepareScenario(
                initialRows = listOf(
                    row(
                        quote = "Deus criou os",
                        color = green.key,
                    ),
                ),
            )
            val previous = repository.updateColor(
                fragments = listOf(fragment("criou")),
                color = yellow,
            )

            // When
            repository.restore(previous)

            // Then
            assertEquals(
                expected = setOf(
                    pendingRow(
                        quote = "Deus criou os",
                        color = green.key,
                    ),
                    pendingRow(
                        quote = "criou",
                        color = null,
                    ),
                    pendingRow(
                        quote = "os",
                        color = null,
                    ),
                ),
                actual = rangeDao.rows.value.toSet(),
            )
        }

    @Test
    fun `GIVEN a phrase painted on a clean verse WHEN restoring it THEN removes the range`() = runTest {
        // Given
        prepareScenario()
        val previous = repository.updateColor(
            fragments = listOf(fragment("criou")),
            color = yellow,
        )

        // When
        repository.restore(previous)

        // Then
        assertEquals(
            expected = listOf(
                pendingRow(
                    quote = "criou",
                    color = null,
                ),
            ),
            actual = rangeDao.rows.value,
        )
    }

    @Test
    fun `GIVEN a verse painted again since the edit WHEN restoring the edit THEN leaves the verse alone`() = runTest {
        // Given
        prepareScenario()
        val previous = repository.updateColor(
            fragments = listOf(fragment("criou")),
            color = yellow,
        )
        repository.updateColor(
            fragments = listOf(fragment("Deus")),
            color = green,
        )
        val rowsBeforeRestoring = rangeDao.rows.value

        // When
        repository.restore(previous)

        // Then
        assertEquals(
            expected = rowsBeforeRestoring,
            actual = rangeDao.rows.value,
        )
    }

    @Test
    fun `GIVEN a cleared range WHEN restoring it THEN colors its row again`() = runTest {
        // Given
        prepareScenario(initialRows = listOf(row("criou")))
        val previous = repository.updateColor(
            fragments = listOf(fragment("criou")),
            color = null,
        )

        // When
        repository.restore(previous)

        // Then
        assertEquals(
            expected = listOf(pendingRow("criou")),
            actual = rangeDao.rows.value,
        )
    }

    @Test
    fun `GIVEN an edit that changed nothing WHEN restoring it THEN writes nothing`() = runTest {
        // Given
        val stored = row("criou")
        prepareScenario(initialRows = listOf(stored))
        val previous = repository.updateColor(
            fragments = listOf(fragment("criou")),
            color = yellow,
        )

        // When
        repository.restore(previous)

        // Then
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
    fun `GIVEN ranges in two verses WHEN removing all of one THEN leaves pending tombstones only there`() = runTest {
        // Given
        val otherVerse = row(
            quote = "Deus",
            verseNumber = 2,
        )
        prepareScenario(initialRows = listOf(row("Deus"), row("terra"), otherVerse))

        // When
        repository.removeAll(listOf(verseRef(1)))

        // Then
        assertEquals(
            expected = setOf(
                pendingRow(
                    quote = "Deus",
                    color = null,
                ),
                pendingRow(
                    quote = "terra",
                    color = null,
                ),
                otherVerse,
            ),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    @Test
    fun `GIVEN a range already removed WHEN removing all of the verse THEN does not mark it pending again`() = runTest {
        // Given
        val tombstone = row(
            quote = "Deus",
            color = null,
        )
        prepareScenario(initialRows = listOf(tombstone))

        // When
        repository.removeAll(listOf(verseRef(1)))

        // Then
        assertEquals(
            expected = listOf(tombstone),
            actual = rangeDao.rows.value,
        )
    }

    @Test
    fun `GIVEN a range in a color this version does not know WHEN removing all of the verse THEN keeps its row`() =
        runTest {
            // Given
            val unknown = row(
                quote = "criou",
                color = UNKNOWN_COLOR,
            )
            prepareScenario(initialRows = listOf(unknown, row("Deus")))

            // When
            repository.removeAll(listOf(verseRef(1)))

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

    @Test
    fun `GIVEN a placed and a displaced range WHEN removing the displaced ones THEN keeps the placed one`() = runTest {
        // Given
        val placed = row("terra")
        val displaced = row("Deus").copy(quote = "Reis")
        prepareScenario(initialRows = listOf(placed, displaced))

        // When
        repository.removeDisplaced(listOf(verseRef(1)))

        // Then
        assertEquals(
            expected = setOf(
                placed,
                displaced.copy(
                    color = null,
                    updatedAtEpochMillis = NOW,
                    isPendingSync = true,
                ),
            ),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    @Test
    fun `GIVEN ranges of a color in two versions WHEN removing the color THEN clears it from both`() = runTest {
        // Given
        val webChapter = chapter.copy(bibleVersionId = "WEB")
        val otherColor = row(
            quote = "terra",
            color = green.key,
        )
        val webRow = row(
            quote = "Deus",
            chapterRef = webChapter,
        )
        prepareScenario(initialRows = listOf(row("Deus"), webRow, otherColor))

        // When
        repository.removeAllWithColor(yellow.key)

        // Then
        assertEquals(
            expected = setOf(
                pendingRow(
                    quote = "Deus",
                    color = null,
                ),
                webRow.copy(
                    color = null,
                    updatedAtEpochMillis = NOW,
                    isPendingSync = true,
                ),
                otherColor,
            ),
            actual = rangeDao.rows.value.toSet(),
        )
    }

    private fun pendingRow(
        quote: String,
        color: String? = yellow.key,
    ): VerseHighlightRangeRow = row(
        quote = quote,
        color = color,
        updatedAt = NOW,
        isPendingSync = true,
    )

    private fun prepareScenario(initialRows: List<VerseHighlightRangeRow> = emptyList()) {
        val texts: Map<VerseRef, String> = mapOf(
            verseRef(1) to TEXT,
            verseRef(2) to TEXT,
        )
        rangeDao = FakeVerseHighlightRangeDao(
            initialRows = initialRows,
            initialTexts = texts,
        )
        repository = VerseHighlightRangeRepositoryFactory(
            rangeDao = rangeDao,
            highlightDao = FakeVerseHighlightDao(),
        ).create(NOW)
    }

    private companion object {
        const val UNKNOWN_COLOR = "gradient-1"
        const val NOW = 5_000L
    }
}
