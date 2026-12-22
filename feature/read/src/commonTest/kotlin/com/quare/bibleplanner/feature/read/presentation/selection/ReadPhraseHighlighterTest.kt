package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.feature.read.fake.FakePhraseHighlights
import com.quare.bibleplanner.feature.read.fake.FakeVerseSelectionStore
import com.quare.bibleplanner.feature.read.fixture.readSelectionUseCases
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadPhraseHighlighterTest {
    private val noticeDuration = 6.seconds
    private val green: HighlightColor = HighlightColor.Preset(PresetHighlightColor.GREEN)
    private val custom: HighlightColor = HighlightColor.Custom(
        hue = 265,
        saturation = 80,
        lightness = 62,
    )
    private val firstWords = fragment(
        verseNumber = 1,
        quote = "In the beginning",
    )
    private val otherWords = fragment(
        verseNumber = 2,
        quote = "The earth",
    )
    private lateinit var phraseHighlights: FakePhraseHighlights
    private val undoneEvent = "phrase_highlight_undone" to emptyMap<String, Any>()
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var highlighter: ReadPhraseHighlighter

    @Test
    fun `GIVEN a last used colour WHEN highlighting over two verses THEN applies it and counts the stroke`() = runTest {
        // Given
        prepareScenario(lastColor = green)

        // When
        highlighter.highlight(listOf(firstWords, otherWords))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("In the beginning" to green, "The earth" to green),
            actual = phraseHighlights.getHighlightedQuotes(),
        )
        assertNotNull(highlighter.notice.value)
        assertEquals(
            expected = listOf(
                "phrase_highlight_applied" to mapOf<String, Any>(
                    "color" to "green",
                    "is_custom" to false,
                    "verse_count" to 2,
                    "source" to "stylus",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a custom last colour WHEN highlighting THEN counts the stroke as custom`() = runTest {
        // Given
        prepareScenario(lastColor = custom)

        // When
        highlighter.highlight(listOf(firstWords))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                "phrase_highlight_applied" to mapOf<String, Any>(
                    "color" to custom.key,
                    "is_custom" to true,
                    "verse_count" to 1,
                    "source" to "stylus",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN words that already have the colour WHEN highlighting them THEN shows and counts nothing`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        phraseHighlights.apply(
            fragments = listOf(firstWords),
            color = green,
        )

        // When
        highlighter.highlight(listOf(firstWords))
        runCurrent()

        // Then
        assertNull(highlighter.notice.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a stroke that reached no word WHEN highlighting THEN shows and counts nothing`() = runTest {
        // Given
        prepareScenario(lastColor = green)

        // When
        highlighter.highlight(emptyList())
        runCurrent()

        // Then
        assertNull(highlighter.notice.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a notice WHEN almost six seconds pass THEN it is still shown`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        highlighter.highlight(listOf(firstWords))
        runCurrent()

        // When
        advanceTimeBy(noticeDuration - 1.milliseconds)
        runCurrent()

        // Then
        assertNotNull(highlighter.notice.value)
    }

    @Test
    fun `GIVEN a notice WHEN six seconds pass THEN it leaves and the highlight stays`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        highlighter.highlight(listOf(firstWords))
        runCurrent()

        // When
        advanceTimeBy(noticeDuration)
        runCurrent()

        // Then
        assertNull(highlighter.notice.value)
        assertEquals(
            expected = listOf("In the beginning" to green),
            actual = phraseHighlights.getHighlightedQuotes(),
        )
    }

    @Test
    fun `GIVEN a notice WHEN a second stroke comes THEN a new notice gets its own six seconds`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        highlighter.highlight(listOf(firstWords))
        advanceTimeBy(4.seconds)
        val firstNotice = highlighter.notice.value

        // When
        highlighter.highlight(listOf(otherWords))
        runCurrent()
        val secondNotice = highlighter.notice.value
        advanceTimeBy(noticeDuration - 1.milliseconds)
        runCurrent()

        // Then
        assertNotNull(firstNotice)
        assertNotNull(secondNotice)
        assertNotEquals(
            illegal = firstNotice.strokeNumber,
            actual = secondNotice.strokeNumber,
        )
        assertEquals(
            expected = secondNotice,
            actual = highlighter.notice.value,
        )
    }

    @Test
    fun `GIVEN words in another colour WHEN undoing a stroke over them THEN restores that colour`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        phraseHighlights.apply(
            fragments = listOf(firstWords),
            color = custom,
        )
        highlighter.highlight(listOf(firstWords))
        runCurrent()

        // When
        highlighter.undo()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("In the beginning" to custom),
            actual = phraseHighlights.getHighlightedQuotes(),
        )
        assertEquals(
            expected = undoneEvent,
            actual = trackedEvents.last(),
        )
        assertNull(highlighter.notice.value)
    }

    @Test
    fun `GIVEN two strokes WHEN undoing twice THEN takes back only the last one`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        highlighter.highlight(listOf(firstWords))
        highlighter.highlight(listOf(otherWords))
        runCurrent()

        // When
        highlighter.undo()
        highlighter.undo()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("In the beginning" to green),
            actual = phraseHighlights.getHighlightedQuotes(),
        )
    }

    @Test
    fun `GIVEN a second stroke being written WHEN undoing the first THEN keeps the second and its notice`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        val nextWords = fragment(
            verseNumber = 1,
            quote = "God created",
        )
        highlighter.highlight(listOf(firstWords))
        runCurrent()
        val firstNotice = highlighter.notice.value

        // When
        highlighter.highlight(listOf(nextWords))
        highlighter.undo()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("In the beginning" to green, "God created" to green),
            actual = phraseHighlights.getHighlightedQuotes(),
        )
        assertNotNull(highlighter.notice.value)
        assertNotEquals(
            illegal = firstNotice,
            actual = highlighter.notice.value,
        )
        assertFalse(undoneEvent in trackedEvents)
    }

    @Test
    fun `GIVEN an undo WHEN the reader closes the notice right after the tap THEN still takes the highlight back`() =
        runTest {
            // Given
            prepareScenario(lastColor = green)
            highlighter.highlight(listOf(firstWords))
            runCurrent()

            // When
            highlighter.undo()
            highlighter.dismissNotice()
            runCurrent()

            // Then
            assertTrue(phraseHighlights.getHighlightedQuotes().isEmpty())
            assertEquals(
                expected = undoneEvent,
                actual = trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a dismissed notice WHEN undoing THEN the highlight stays`() = runTest {
        // Given
        prepareScenario(lastColor = green)
        highlighter.highlight(listOf(firstWords))
        runCurrent()
        highlighter.dismissNotice()
        val noticeAfterDismissal = highlighter.notice.value

        // When
        highlighter.undo()
        runCurrent()

        // Then
        assertNull(noticeAfterDismissal)
        assertEquals(
            expected = listOf("In the beginning" to green),
            actual = phraseHighlights.getHighlightedQuotes(),
        )
    }

    // Why: each quote starts where the text has it, since two phrases of one verse must not cover the same words.
    private fun fragment(
        verseNumber: Int,
        quote: String,
    ): PhraseFragment = PhraseFragment(
        ref = VerseRef(
            chapter = ChapterRef(
                bibleVersionId = "WEB",
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
            verseNumber = verseNumber,
        ),
        startOffset = TEXT.indexOf(quote),
        endOffset = TEXT.indexOf(quote) + quote.length,
        quote = quote,
    )

    private fun TestScope.prepareScenario(lastColor: HighlightColor) {
        phraseHighlights = FakePhraseHighlights().apply { this.lastColor = lastColor }
        trackedEvents = mutableListOf()
        highlighter = ReadPhraseHighlighter(
            scope = backgroundScope,
            selectionUseCases = readSelectionUseCases(
                selectionStore = FakeVerseSelectionStore(),
                phraseHighlights = phraseHighlights,
            ),
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val TEXT = "In the beginning God created. The earth was formless."
    }
}
