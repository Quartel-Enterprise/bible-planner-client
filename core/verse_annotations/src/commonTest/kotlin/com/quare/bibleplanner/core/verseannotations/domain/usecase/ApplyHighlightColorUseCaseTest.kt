package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ApplyHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ApplyHighlightColorUseCaseTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private val yellow = HighlightColor.Preset(PresetHighlightColor.YELLOW)
    private val green = HighlightColor.Preset(PresetHighlightColor.GREEN)
    private val refs = listOf(verseRef(1), verseRef(2))
    private lateinit var useCase: ApplyHighlightColorUseCase
    private lateinit var repository: FakeVerseHighlightRepository
    private lateinit var rangeRepository: FakeVerseHighlightRangeRepository

    @Test
    fun `GIVEN no selected verse has the color WHEN applying it THEN colors every selected verse`() = runTest {
        // Given
        prepareScenario()

        // When
        val isApplied = useCase(
            refs = refs,
            color = yellow,
        )

        // Then
        assertTrue(isApplied)
        assertEquals(
            expected = refs.associateWith { yellow },
            actual = repository.colors.value,
        )
    }

    @Test
    fun `GIVEN part of the selection has the color WHEN applying it THEN colors the whole selection`() = runTest {
        // Given
        prepareScenario(initialColors = mapOf(verseRef(1) to yellow))

        // When
        val isApplied = useCase(
            refs = refs,
            color = yellow,
        )

        // Then
        assertTrue(isApplied)
        assertEquals(
            expected = refs.associateWith { yellow },
            actual = repository.colors.value,
        )
    }

    @Test
    fun `GIVEN every selected verse has the color WHEN applying it THEN clears the highlight`() = runTest {
        // Given
        prepareScenario(initialColors = refs.associateWith { yellow })

        // When
        val isApplied = useCase(
            refs = refs,
            color = yellow,
        )

        // Then
        assertFalse(isApplied)
        assertTrue(repository.colors.value.isEmpty())
    }

    @Test
    fun `GIVEN the selection has another color WHEN applying a color THEN replaces it instead of clearing`() = runTest {
        // Given
        prepareScenario(initialColors = refs.associateWith { green })

        // When
        useCase(
            refs = refs,
            color = yellow,
        )

        // Then
        assertEquals(
            expected = refs.associateWith { yellow },
            actual = repository.colors.value,
        )
        assertNull(
            repository.colors.value.values
                .find { it == green },
        )
    }

    @Test
    fun `GIVEN ranges in the selected verses WHEN applying a color THEN removes the ranges of those verses only`() =
        runTest {
            // Given
            val otherVerse = phrases(verseNumber = 3)
            prepareScenario(initialPhrases = listOf(phrases(verseNumber = 1), otherVerse))

            // When
            useCase(
                refs = refs,
                color = green,
            )

            // Then
            assertEquals(
                expected = listOf(otherVerse),
                actual = rangeRepository.phrases.value,
            )
        }

    @Test
    fun `GIVEN a verse with its color and ranges WHEN tapping the active color THEN clears it and keeps the ranges`() =
        runTest {
            // Given
            val phrases = phrases(verseNumber = 1)
            prepareScenario(
                initialColors = mapOf(verseRef(1) to yellow),
                initialPhrases = listOf(phrases),
            )

            // When
            val isApplied = useCase(
                refs = listOf(verseRef(1)),
                color = yellow,
            )

            // Then
            assertFalse(isApplied)
            assertTrue(repository.colors.value.isEmpty())
            assertEquals(
                expected = listOf(phrases),
                actual = rangeRepository.phrases.value,
            )
        }

    @Test
    fun `GIVEN a verse in the color of a displaced range WHEN tapping it THEN clears it and keeps the ranges`() =
        runTest {
            // Given
            prepareScenario(
                initialPhrases = listOf(
                    phrases(
                        verseNumber = 1,
                        displacedColor = green,
                    ),
                ),
            )

            // When
            val isApplied = useCase(
                refs = listOf(verseRef(1)),
                color = green,
            )

            // Then
            assertFalse(isApplied)
            assertTrue(repository.colors.value.isEmpty())
            assertEquals(
                expected = listOf(phrases(verseNumber = 1)),
                actual = rangeRepository.phrases.value,
            )
        }

    @Test
    fun `GIVEN a verse whose own color hides a displaced one WHEN tapping the hidden color THEN applies it`() =
        runTest {
            // Given
            prepareScenario(
                initialColors = mapOf(verseRef(1) to yellow),
                initialPhrases = listOf(
                    phrases(
                        verseNumber = 1,
                        displacedColor = green,
                    ),
                ),
            )

            // When
            val isApplied = useCase(
                refs = listOf(verseRef(1)),
                color = green,
            )

            // Then
            assertTrue(isApplied)
            assertEquals(
                expected = mapOf(verseRef(1) to green),
                actual = repository.colors.value,
            )
            assertTrue(rangeRepository.phrases.value.isEmpty())
        }

    private fun phrases(
        verseNumber: Int,
        displacedColor: HighlightColor? = null,
    ): VersePhraseHighlights = VersePhraseHighlights(
        ref = verseRef(verseNumber),
        ranges = listOf(
            VerseHighlightRange(
                ref = verseRef(verseNumber),
                startOffset = 0,
                endOffset = 4,
                color = yellow,
                quote = "Deus",
                updatedAtEpochMillis = 0L,
            ),
        ),
        displacedHighlight = displacedColor?.let { color ->
            VerseHighlight(
                ref = verseRef(verseNumber),
                color = color,
                updatedAtEpochMillis = 0L,
            )
        },
    )

    private fun verseRef(verseNumber: Int): VerseRef = VerseRef(
        chapter = testChapter,
        verseNumber = verseNumber,
    )

    private fun prepareScenario(
        initialColors: Map<VerseRef, HighlightColor> = emptyMap(),
        initialPhrases: List<VersePhraseHighlights> = emptyList(),
    ) {
        repository = FakeVerseHighlightRepository(initialColors = initialColors)
        rangeRepository = FakeVerseHighlightRangeRepository(initialPhrases = initialPhrases)
        useCase = ApplyHighlightColorUseCase(
            verseHighlightRepository = repository,
            verseHighlightRangeRepository = rangeRepository,
        )
    }
}
