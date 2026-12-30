package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.feature.read.fixture.ReadSelectionReader
import com.quare.bibleplanner.feature.read.fixture.readChapter
import com.quare.bibleplanner.feature.read.presentation.model.VersePick
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadSelectionHandlerPickTest {
    private val chapterWithoutVerseThree = readChapter(
        chapterNumber = 1,
        verseCount = 5,
    ).let { chapter -> chapter.copy(verses = chapter.verses.filterNot { verse -> verse.number == 3 }) }
    private lateinit var reader: ReadSelectionReader
    private var eventCountBeforePick = 0

    @Test
    fun `GIVEN nothing selected WHEN clicking a number alone THEN selects its verse`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.pickNumber(
            verseNumber = 2,
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN several verses WHEN clicking one of them alone THEN keeps only that one`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1, 2, 3))

        // When
        reader.pickNumber(
            verseNumber = 2,
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN several verses WHEN clicking another one alone THEN replaces them with it`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1, 2))

        // When
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a verse of another chapter WHEN clicking the same number alone THEN moves the selection there`() =
        runTest {
            // Given
            prepareScenario(selectedVerses = listOf(2))

            // When
            reader.pickNumber(
                verseNumber = 2,
                pick = VersePick.ONLY,
                pickedChapter = reader.otherChapter,
            )
            runCurrent()

            // Then
            assertVersesPicked(
                verseNumbers = listOf(2),
                isSelected = true,
                chapter = reader.otherChapter,
            )
        }

    @Test
    fun `GIVEN an open phrase WHEN clicking the number of its verse alone THEN selects the whole verse`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "beginning")

        // When
        reader.pickNumber(
            verseNumber = 1,
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN clicking a word alone THEN selects the verse of the word`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "beginning")

        // When
        reader.pickWord(
            verseNumber = 3,
            word = "appeared",
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN one selected verse WHEN clicking its number alone THEN empties the selection and closes its panel`() =
        runTest {
            // Given
            prepareScenario(selectedVerses = listOf(2))

            // When
            reader.pickNumber(
                verseNumber = 2,
                pick = VersePick.ONLY,
            )
            runCurrent()

            // Then
            assertSelectionEmptied()
        }

    @Test
    fun `GIVEN one selected verse WHEN clicking its text alone THEN empties the selection and closes its panel`() =
        runTest {
            // Given
            prepareScenario(selectedVerses = listOf(1))

            // When
            reader.pickWord(
                verseNumber = 1,
                word = "God",
                pick = VersePick.ONLY,
            )
            runCurrent()

            // Then
            assertSelectionEmptied()
        }

    @Test
    fun `GIVEN nothing selected WHEN clicking a highlighted word alone THEN selects the highlighted phrase`() =
        runTest {
            // Given
            prepareScenario()

            // When
            reader.pickWord(
                verseNumber = 2,
                word = "was",
                pick = VersePick.ONLY,
            )
            runCurrent()

            // Then
            assertHighlightSelected(chapter = reader.chapter)
        }

    @Test
    fun `GIVEN a verse of another chapter WHEN clicking a highlighted word alone THEN selects that phrase`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1))

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "earth",
            pick = VersePick.ONLY,
            pickedChapter = reader.otherChapter,
        )
        runCurrent()

        // Then
        assertHighlightSelected(chapter = reader.otherChapter)
    }

    @Test
    fun `GIVEN nothing selected WHEN clicking a word with no highlight alone THEN selects its verse`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "formless",
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN clicking a highlighted word of another alone THEN selects the whole verse`() =
        runTest {
            // Given
            prepareScenario(selectedVerses = listOf(1))

            // When
            reader.pickWord(
                verseNumber = 2,
                word = "earth",
                pick = VersePick.ONLY,
            )
            runCurrent()

            // Then
            assertVersesPicked(
                verseNumbers = listOf(2),
                isSelected = true,
            )
        }

    @Test
    fun `GIVEN an open phrase WHEN clicking a highlighted word alone THEN selects the whole verse`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "God")

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "earth",
            pick = VersePick.ONLY,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN toggling on a highlighted word THEN selects the whole verse`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "was",
            pick = VersePick.TOGGLE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN taking a range to a highlighted word THEN selects the whole verse`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "was",
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN toggling another THEN adds it`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(3))

        // When
        reader.pickNumber(
            verseNumber = 1,
            pick = VersePick.TOGGLE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1, 3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN several verses WHEN toggling one of them THEN takes out only that one`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1, 2, 3))

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "formless",
            pick = VersePick.TOGGLE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1, 3),
            isSelected = false,
        )
    }

    @Test
    fun `GIVEN one selected verse WHEN toggling it THEN empties the selection and closes its panel`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(2))

        // When
        reader.pickNumber(
            verseNumber = 2,
            pick = VersePick.TOGGLE,
        )
        runCurrent()

        // Then
        assertSelectionEmptied()
    }

    @Test
    fun `GIVEN an open phrase WHEN toggling a verse by its number THEN selects that verse alone`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "God")

        // When
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.TOGGLE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN toggling a word of its verse THEN selects the whole verse`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "God")

        // When
        reader.pickWord(
            verseNumber = 1,
            word = "created",
            pick = VersePick.TOGGLE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN taking a range to a later one THEN selects every verse between them`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1))

        // When
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1, 2, 3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN taking a range to a later word THEN selects every verse between them`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1))

        // When
        reader.pickWord(
            verseNumber = 3,
            word = "appeared",
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1, 2, 3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN several verses WHEN taking a range to an earlier one THEN runs from it to the end of the selection`() =
        runTest {
            // Given
            prepareScenario(selectedVerses = listOf(2, 3))

            // When
            reader.pickNumber(
                verseNumber = 1,
                pick = VersePick.RANGE,
            )
            runCurrent()

            // Then
            assertVersesPicked(
                verseNumbers = listOf(1, 2, 3),
                isSelected = true,
            )
        }

    @Test
    fun `GIVEN several verses WHEN taking a range to one inside THEN runs from the last one clicked`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1, 2, 3))

        // When
        reader.pickNumber(
            verseNumber = 2,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2, 3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN verses with a gap WHEN taking a range to the first one THEN fills the gap`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1, 3))

        // When
        reader.pickNumber(
            verseNumber = 1,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1, 2, 3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a range from a verse WHEN taking it to the other side THEN still starts at that verse`() = runTest {
        // Given
        prepareScenario()
        reader.pickNumber(
            verseNumber = 2,
            pick = VersePick.ONLY,
        )
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.RANGE,
        )

        // When
        reader.pickNumber(
            verseNumber = 1,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertEquals(listOf(1, 2), reader.selection?.verseNumbers)
    }

    @Test
    fun `GIVEN a verse taken out WHEN taking a range THEN runs from the start of what is left`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1, 2, 2))

        // When
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertEquals(listOf(1, 2, 3), reader.selection?.verseNumbers)
    }

    @Test
    fun `GIVEN one selected verse WHEN taking a range to it THEN keeps it selected`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(2))

        // When
        reader.pickNumber(
            verseNumber = 2,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(2),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN taking a range to a verse THEN selects it alone`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(3),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN a verse of another chapter WHEN taking a range THEN selects the clicked verse alone`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1))

        // When
        reader.pickNumber(
            verseNumber = 3,
            pick = VersePick.RANGE,
            pickedChapter = reader.otherChapter,
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(3),
            isSelected = true,
            chapter = reader.otherChapter,
        )
    }

    @Test
    fun `GIVEN a version that leaves a number out WHEN taking a range over it THEN skips that number`() = runTest {
        // Given
        prepareScenario(selectedVerses = listOf(1))

        // When
        reader.pickNumber(
            verseNumber = 5,
            pick = VersePick.RANGE,
            shownChapters = listOf(chapterWithoutVerseThree),
        )
        runCurrent()

        // Then
        assertVersesPicked(
            verseNumbers = listOf(1, 2, 4, 5),
            isSelected = true,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN taking a range to a later word THEN extends the phrase to it`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "created")

        // When
        reader.pickWord(
            verseNumber = 2,
            word = "earth",
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertPhraseExtended(
            quote = "created The earth",
            verseNumbers = listOf(1, 2),
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN taking a range to an earlier word THEN starts the phrase at it`() = runTest {
        // Given
        prepareScenario(heldWord = 2 to "earth")

        // When
        reader.pickWord(
            verseNumber = 1,
            word = "created",
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertPhraseExtended(
            quote = "created The earth",
            verseNumbers = listOf(1, 2),
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN taking a range to a later number THEN selects whole verses from its first`() =
        runTest {
            // Given
            prepareScenario(heldWord = 1 to "God")

            // When
            reader.pickNumber(
                verseNumber = 3,
                pick = VersePick.RANGE,
            )
            runCurrent()

            // Then
            assertVersesPicked(
                verseNumbers = listOf(1, 2, 3),
                isSelected = true,
            )
        }

    @Test
    fun `GIVEN a phrase of another chapter WHEN taking a range to a word THEN selects the clicked verse alone`() =
        runTest {
            // Given
            prepareScenario(heldWord = 1 to "God")

            // When
            reader.pickWord(
                verseNumber = 3,
                word = "appeared",
                pick = VersePick.RANGE,
                pickedChapter = reader.otherChapter,
            )
            runCurrent()

            // Then
            assertVersesPicked(
                verseNumbers = listOf(3),
                isSelected = true,
                chapter = reader.otherChapter,
            )
        }

    @Test
    fun `GIVEN an open phrase WHEN taking a range to a place with no word THEN leaves the phrase`() = runTest {
        // Given
        prepareScenario(heldWord = 1 to "God")

        // When
        reader.pickWord(
            verseNumber = 3,
            word = "—",
            pick = VersePick.RANGE,
        )
        runCurrent()

        // Then
        assertEquals("God", reader.selection?.phraseQuote)
        assertEquals(emptyList(), getEventsOfPick())
        assertEquals(emptyList(), reader.commands)
    }

    private fun getEventsOfPick(): List<Pair<String, Map<String, Any>>> =
        reader.trackedEvents.drop(eventCountBeforePick)

    private fun assertVersesPicked(
        verseNumbers: List<Int>,
        isSelected: Boolean,
        chapter: ChapterRef = reader.chapter,
    ) {
        assertEquals(verseNumbers, reader.selection?.verseNumbers)
        assertEquals(false, reader.selection?.isPhrase)
        assertEquals(chapter, reader.selection?.chapter)
        assertEquals(emptyList(), reader.commands)
        assertEquals(
            expected = listOf(
                "verse_selection_toggled" to mapOf<String, Any>(
                    "is_selected" to isSelected,
                    "verse_count" to verseNumbers.size,
                ),
            ),
            actual = getEventsOfPick(),
        )
    }

    private fun assertSelectionEmptied() {
        assertNull(reader.selection)
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), reader.commands)
        assertEquals(
            expected = listOf(
                "verse_selection_toggled" to mapOf<String, Any>(
                    "is_selected" to false,
                    "verse_count" to 0,
                ),
            ),
            actual = getEventsOfPick(),
        )
    }

    private fun assertHighlightSelected(chapter: ChapterRef) {
        assertEquals("earth was", reader.selection?.phraseQuote)
        assertEquals(chapter, reader.selection?.chapter)
        assertEquals(emptyList(), reader.commands)
        assertEquals(
            expected = listOf(
                "phrase_selected" to mapOf<String, Any>(
                    "method" to "highlight",
                    "verse_count" to 1,
                ),
            ),
            actual = getEventsOfPick(),
        )
    }

    private fun assertPhraseExtended(
        quote: String,
        verseNumbers: List<Int>,
    ) {
        assertEquals(quote, reader.selection?.phraseQuote)
        assertEquals(verseNumbers, reader.selection?.verseNumbers)
        assertEquals(emptyList(), reader.commands)
        assertEquals(
            expected = listOf(
                "phrase_extended" to mapOf<String, Any>("verse_count" to verseNumbers.size),
            ),
            actual = getEventsOfPick(),
        )
    }

    private fun TestScope.prepareScenario(
        selectedVerses: List<Int> = emptyList(),
        heldWord: Pair<Int, String>? = null,
    ) {
        reader = ReadSelectionReader(
            testScope = this,
            isHintPending = false,
        )
        runCurrent()
        selectedVerses.forEach(reader::toggleVerse)
        heldWord?.let { (verseNumber, word) ->
            reader.hold(
                verseNumber = verseNumber,
                word = word,
            )
        }
        eventCountBeforePick = reader.trackedEvents.size
    }
}
