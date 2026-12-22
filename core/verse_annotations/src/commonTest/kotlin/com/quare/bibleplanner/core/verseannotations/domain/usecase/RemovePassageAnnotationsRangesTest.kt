package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.AnnotatedPassage
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.RemovePassageAnnotationsUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeSavedVerseRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.chapter
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseHighlight
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RemovePassageAnnotationsRangesTest {
    private val range = range("Deus")
    private val otherVersePhrases = VersePhraseHighlights(
        ref = verseRef(2),
        ranges = listOf(
            range(
                quote = "Deus",
                verseNumber = 2,
            ),
        ),
        displacedHighlight = verseHighlight(
            color = green,
            verseNumber = 2,
        ),
    )
    private lateinit var useCase: RemovePassageAnnotationsUseCase
    private lateinit var rangeRepository: FakeVerseHighlightRangeRepository

    @Test
    fun `GIVEN a passage with ranges WHEN removing its annotations THEN removes the ranges of its verse only`() =
        runTest {
            // Given
            prepareScenario(
                VersePhraseHighlights(
                    ref = verseRef(1),
                    ranges = listOf(range),
                    displacedHighlight = null,
                ),
            )

            // When
            useCase(
                passage(
                    color = null,
                    ranges = listOf(range),
                ),
            )

            // Then
            assertEquals(
                expected = listOf(otherVersePhrases),
                actual = rangeRepository.phrases.value,
            )
        }

    @Test
    fun `GIVEN a passage in the color of a displaced range WHEN removing its annotations THEN removes that range`() =
        runTest {
            // Given
            val displacedPhrases = VersePhraseHighlights(
                ref = verseRef(1),
                ranges = emptyList(),
                displacedHighlight = verseHighlight(green),
            )
            prepareScenario(displacedPhrases)

            // When
            useCase(
                passage(
                    color = green,
                    ranges = emptyList(),
                ),
            )

            // Then
            assertEquals(
                expected = listOf(displacedPhrases.copy(displacedHighlight = null), otherVersePhrases),
                actual = rangeRepository.phrases.value,
            )
        }

    private fun passage(
        color: HighlightColor?,
        ranges: List<VerseHighlightRange>,
    ): AnnotatedPassage = AnnotatedPassage(
        chapter = chapter,
        verseNumbers = listOf(1),
        highlightColor = color,
        highlightRanges = ranges,
        isSaved = false,
        note = null,
        updatedAtEpochMillis = 0L,
    )

    private fun prepareScenario(phrases: VersePhraseHighlights) {
        rangeRepository = FakeVerseHighlightRangeRepository(initialPhrases = listOf(phrases, otherVersePhrases))
        useCase = RemovePassageAnnotationsUseCase(
            verseHighlightRepository = FakeVerseHighlightRepository(),
            verseHighlightRangeRepository = rangeRepository,
            savedVerseRepository = FakeSavedVerseRepository(),
            verseNoteRepository = FakeVerseNoteRepository(),
        )
    }
}
