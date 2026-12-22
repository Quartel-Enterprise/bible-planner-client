package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.factory.PhraseFragmentFactory
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRangesChange
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ApplyPhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.GetPhraseFragmentsUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.RemovePhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.TogglePhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.UndoPhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.TEXT
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.chapter
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.fragment
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseHighlight
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PhraseHighlightUseCasesTest {
    private val fragments = listOf(
        fragment("a terra"),
        fragment(
            quote = "No princípio",
            verseNumber = 2,
        ),
    )
    private val changesByVerse = mapOf(
        verseRef(1) to VerseRangesChange(
            previousRanges = listOf(
                range(
                    quote = "terra",
                    color = green,
                ),
            ),
            appliedRanges = listOf(range("terra")),
        ),
    )
    private lateinit var repository: FakeVerseHighlightRangeRepository
    private lateinit var getPhraseFragments: GetPhraseFragmentsUseCase
    private lateinit var applyPhraseHighlight: ApplyPhraseHighlightUseCase
    private lateinit var removePhraseHighlight: RemovePhraseHighlightUseCase
    private lateinit var togglePhraseHighlight: TogglePhraseHighlightUseCase
    private lateinit var undoPhraseHighlight: UndoPhraseHighlightUseCase

    @Test
    fun `GIVEN a selection dragged backwards across verses WHEN getting its fragments THEN reads every verse of it`() =
        runTest {
            // Given
            prepareScenario()
            val selection = PhraseSelection(
                chapter = chapter,
                start = VersePosition(
                    verseNumber = 2,
                    offset = TEXT.indexOf("princípio") + 2,
                ),
                end = VersePosition(
                    verseNumber = 1,
                    offset = TEXT.indexOf("a terra"),
                ),
            )

            // When
            val result = getPhraseFragments(
                selection = selection,
                textByVerse = mapOf(
                    1 to TEXT,
                    2 to TEXT,
                    3 to TEXT,
                ),
            )

            // Then
            assertEquals(
                expected = fragments,
                actual = result,
            )
        }

    @Test
    fun `GIVEN a phrase already in the color WHEN applying it with the stylus THEN paints it and never clears`() =
        runTest {
            // Given
            prepareScenario(phrases = phrasesInYellow())

            // When
            val edit = applyPhraseHighlight(
                fragments = fragments,
                color = yellow,
            )

            // Then
            assertEquals(
                expected = listOf(fragments to yellow),
                actual = repository.updateColorCalls,
            )
            assertEquals(
                expected = PhraseHighlightEdit(
                    isApplied = true,
                    changesByVerse = changesByVerse,
                ),
                actual = edit,
            )
        }

    @Test
    fun `GIVEN highlighted fragments WHEN removing their highlight THEN clears them and returns what they had`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val edit = removePhraseHighlight(fragments)

            // Then
            assertEquals(
                expected = listOf(fragments to null),
                actual = repository.updateColorCalls,
            )
            assertEquals(
                expected = PhraseHighlightEdit(
                    isApplied = false,
                    changesByVerse = changesByVerse,
                ),
                actual = edit,
            )
        }

    @Test
    fun `GIVEN every fragment covered by the color WHEN toggling it THEN clears only the fragments`() = runTest {
        // Given
        prepareScenario(phrases = phrasesInYellow())

        // When
        val edit = togglePhraseHighlight(
            fragments = fragments,
            color = yellow,
        )

        // Then
        assertEquals(
            expected = listOf(fragments to null),
            actual = repository.updateColorCalls,
        )
        assertEquals(
            expected = PhraseHighlightEdit(
                isApplied = false,
                changesByVerse = changesByVerse,
            ),
            actual = edit,
        )
    }

    @Test
    fun `GIVEN one fragment without the color WHEN toggling it THEN applies it to all`() = runTest {
        // Given
        prepareScenario(phrases = phrasesInYellow().take(1))

        // When
        val edit = togglePhraseHighlight(
            fragments = fragments,
            color = yellow,
        )

        // Then
        assertEquals(
            expected = listOf(fragments to yellow),
            actual = repository.updateColorCalls,
        )
        assertEquals(
            expected = true,
            actual = edit.isApplied,
        )
    }

    @Test
    fun `GIVEN a fragment only partly in the color WHEN toggling it THEN applies it`() = runTest {
        // Given
        val fragment = fragment("Deus criou")
        prepareScenario(phrases = listOf(phrasesOfVerse(range("Deus"))))

        // When
        togglePhraseHighlight(
            fragments = listOf(fragment),
            color = yellow,
        )

        // Then
        assertEquals(
            expected = listOf(listOf(fragment) to yellow),
            actual = repository.updateColorCalls,
        )
    }

    @Test
    fun `GIVEN fragments covered by a color WHEN toggling another color THEN applies the other`() = runTest {
        // Given
        prepareScenario(phrases = phrasesInYellow())

        // When
        togglePhraseHighlight(
            fragments = fragments,
            color = green,
        )

        // Then
        assertEquals(
            expected = listOf(fragments to green),
            actual = repository.updateColorCalls,
        )
    }

    @Test
    fun `GIVEN a verse that only shows the color of a displaced range WHEN toggling that color THEN applies it`() =
        runTest {
            // Given
            val fragment = fragment("Deus")
            prepareScenario(
                phrases = listOf(
                    VersePhraseHighlights(
                        ref = verseRef(1),
                        ranges = emptyList(),
                        displacedHighlight = verseHighlight(yellow),
                    ),
                ),
            )

            // When
            togglePhraseHighlight(
                fragments = listOf(fragment),
                color = yellow,
            )

            // Then
            assertEquals(
                expected = listOf(listOf(fragment) to yellow),
                actual = repository.updateColorCalls,
            )
        }

    @Test
    fun `GIVEN an edit WHEN undoing it THEN restores the ranges its verses had`() = runTest {
        // Given
        prepareScenario()
        val edit = PhraseHighlightEdit(
            isApplied = true,
            changesByVerse = changesByVerse,
        )

        // When
        undoPhraseHighlight(edit)

        // Then
        assertEquals(
            expected = listOf(changesByVerse),
            actual = repository.restoreCalls,
        )
    }

    private fun phrasesInYellow(): List<VersePhraseHighlights> = listOf(
        phrasesOfVerse(range("e a terra")),
        phrasesOfVerse(
            range(
                quote = "No princípio",
                verseNumber = 2,
            ),
        ),
    )

    private fun phrasesOfVerse(range: VerseHighlightRange): VersePhraseHighlights = VersePhraseHighlights(
        ref = range.ref,
        ranges = listOf(range),
        displacedHighlight = null,
    )

    private fun prepareScenario(phrases: List<VersePhraseHighlights> = emptyList()) {
        repository = FakeVerseHighlightRangeRepository(
            changesByVerse = changesByVerse,
            initialPhrases = phrases,
        )
        getPhraseFragments = GetPhraseFragmentsUseCase(PhraseFragmentFactory())
        applyPhraseHighlight = ApplyPhraseHighlightUseCase(repository)
        removePhraseHighlight = RemovePhraseHighlightUseCase(repository)
        togglePhraseHighlight = TogglePhraseHighlightUseCase(
            verseHighlightRangeRepository = repository,
            applyPhraseHighlight = applyPhraseHighlight,
            removePhraseHighlight = removePhraseHighlight,
        )
        undoPhraseHighlight = UndoPhraseHighlightUseCase(repository)
    }
}
