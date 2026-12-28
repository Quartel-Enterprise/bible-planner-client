package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.feature.read.fixture.ReadSelectionReader
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadSelectionHandlerTest {
    private lateinit var reader: ReadSelectionReader

    @Test
    fun `GIVEN nothing selected WHEN holding a word THEN selects that word as a phrase`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )

        // Then
        assertEquals(
            expected = "beginning",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = listOf(
                "phrase_selected" to mapOf<String, Any>(
                    "method" to "hold",
                    "verse_count" to 1,
                ),
            ),
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN whole verses selected WHEN holding a word THEN replaces them with the phrase`() = runTest {
        // Given
        prepareScenario()
        reader.toggleVerse(1)
        reader.toggleVerse(3)

        // When
        reader.hold(
            verseNumber = 2,
            word = "formless",
        )

        // Then
        assertEquals(
            expected = "formless",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(2),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN holding a word outside it THEN replaces the phrase`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )

        // When
        reader.hold(
            verseNumber = 2,
            word = "earth",
        )

        // Then
        assertEquals(
            expected = "earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(2),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN holding a place with no word THEN changes nothing`() = runTest {
        // Given
        prepareScenario()
        reader.toggleVerse(1)
        val eventsBefore = reader.trackedEvents.toList()

        // When
        reader.hold(
            verseNumber = 3,
            word = "—",
        )

        // Then
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = false,
            actual = reader.selection?.isPhrase,
        )
        assertEquals(
            expected = eventsBefore,
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a word after it THEN extends the phrase to that word`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "the",
        )

        // When
        reader.tap(
            verseNumber = 1,
            word = "God",
        )

        // Then
        assertEquals(
            expected = "the beginning God",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = "phrase_extended" to mapOf<String, Any>(
                "verse_count" to 1,
            ),
            actual = reader.trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a word before it THEN starts the phrase at that word`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "God",
        )

        // When
        reader.tap(
            verseNumber = 1,
            word = "the",
        )

        // Then
        assertEquals(
            expected = "the beginning God",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a word inside it THEN ends the phrase at that word`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "the",
        )
        reader.tap(
            verseNumber = 1,
            word = "created",
        )

        // When
        reader.tap(
            verseNumber = 1,
            word = "beginning",
        )

        // Then
        assertEquals(
            expected = "the beginning",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a word two verses later THEN takes everything between them`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "God",
        )

        // When
        reader.tap(
            verseNumber = 3,
            word = "Light",
        )

        // Then
        assertEquals(
            expected = "God created The earth was formless Light",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1, 2, 3),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = "phrase_extended" to mapOf<String, Any>(
                "verse_count" to 3,
            ),
            actual = reader.trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a word of an earlier verse THEN starts the phrase there`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 2,
            word = "earth",
        )

        // When
        reader.tap(
            verseNumber = 1,
            word = "created",
        )

        // Then
        assertEquals(
            expected = "created The earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1, 2),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a highlighted word THEN extends the phrase only to that word`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "created",
        )

        // When
        reader.tap(
            verseNumber = 2,
            word = "earth",
        )

        // Then
        assertEquals(
            expected = "created The earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1, 2),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a place with no word THEN leaves the phrase`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 3,
            word = "appeared",
        )
        val eventsBefore = reader.trackedEvents.toList()

        // When
        reader.tap(
            verseNumber = 3,
            word = "—",
        )

        // Then
        assertEquals(
            expected = "appeared",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(3),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = eventsBefore,
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping outside the text THEN ends the selection and closes its panel`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )
        val eventsBefore = reader.trackedEvents.toList()

        // When
        reader.onEvent(ReadPhraseUiEvent.OnOutsideTextClick)
        runCurrent()

        // Then
        assertNull(reader.selection)
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Close(VerseSelectionNavRoute)),
            actual = reader.commands,
        )
        assertEquals(
            expected = eventsBefore + ("verse_selection_cleared" to emptyMap()),
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN whole verses selected WHEN tapping outside the text THEN keeps them`() = runTest {
        // Given
        prepareScenario()
        reader.toggleVerse(1)
        reader.toggleVerse(3)
        val eventsBefore = reader.trackedEvents.toList()

        // When
        reader.onEvent(ReadPhraseUiEvent.OnOutsideTextClick)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(1, 3),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = emptyList(),
            actual = reader.commands,
        )
        assertEquals(
            expected = eventsBefore,
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN a phrase of a chapter not shown WHEN tapping outside the text THEN keeps it`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )

        // When
        reader.handler.onEvent(
            event = ReadPhraseUiEvent.OnOutsideTextClick,
            chapters = emptyList(),
        )
        runCurrent()

        // Then
        assertEquals(
            expected = "beginning",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = emptyList(),
            actual = reader.commands,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN tapping a highlighted word THEN selects the highlighted range again`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.tap(
            verseNumber = 2,
            word = "was",
        )

        // Then
        assertEquals(
            expected = "earth was",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = listOf(
                "phrase_selected" to mapOf<String, Any>(
                    "method" to "highlight",
                    "verse_count" to 1,
                ),
            ),
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN tapping a word with no highlight THEN selects its verse`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.tap(
            verseNumber = 2,
            word = "formless",
        )

        // Then
        assertEquals(
            expected = listOf(2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = false,
            actual = reader.selection?.isPhrase,
        )
        assertEquals(
            expected = listOf(
                "verse_selection_toggled" to mapOf<String, Any>(
                    "is_selected" to true,
                    "verse_count" to 1,
                ),
            ),
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN tapping a highlighted word of another verse THEN selects that verse too`() =
        runTest {
            // Given
            prepareScenario()
            reader.toggleVerse(1)

            // When
            reader.tap(
                verseNumber = 2,
                word = "earth",
            )

            // Then
            assertEquals(
                expected = listOf(1, 2),
                actual = reader.selection?.verseNumbers,
            )
            assertEquals(
                expected = false,
                actual = reader.selection?.isPhrase,
            )
            assertEquals(
                expected = "verse_selection_toggled" to mapOf<String, Any>(
                    "is_selected" to true,
                    "verse_count" to 2,
                ),
                actual = reader.trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN one selected verse WHEN tapping its text THEN empties the selection and closes the panel`() = runTest {
        // Given
        prepareScenario()
        reader.toggleVerse(1)

        // When
        reader.tap(
            verseNumber = 1,
            word = "God",
        )
        runCurrent()

        // Then
        assertNull(reader.selection)
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = reader.commands,
        )
        assertEquals(
            expected = "verse_selection_toggled" to mapOf<String, Any>(
                "is_selected" to false,
                "verse_count" to 0,
            ),
            actual = reader.trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a word of another chapter THEN starts over in that chapter`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "God",
        )

        // When
        reader.tap(
            verseNumber = 1,
            word = "created",
            tappedChapter = reader.otherChapter,
        )

        // Then
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = false,
            actual = reader.selection?.isPhrase,
        )
        assertEquals(
            expected = reader.otherChapter,
            actual = reader.selection?.chapter,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN tapping a highlight of another chapter THEN selects only that range`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "God",
        )

        // When
        reader.tap(
            verseNumber = 2,
            word = "earth",
            tappedChapter = reader.otherChapter,
        )

        // Then
        assertEquals(
            expected = "earth was",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = reader.otherChapter,
            actual = reader.selection?.chapter,
        )
    }

    @Test
    fun `GIVEN a verse with a highlighted range WHEN toggling the verse THEN selects the whole verse`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.toggleVerse(2)

        // Then
        assertEquals(
            expected = listOf(2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = false,
            actual = reader.selection?.isPhrase,
        )
        assertEquals(
            expected = listOf(
                "verse_selection_toggled" to mapOf<String, Any>(
                    "is_selected" to true,
                    "verse_count" to 1,
                ),
            ),
            actual = reader.trackedEvents,
        )
    }

    private fun TestScope.prepareScenario() {
        reader = ReadSelectionReader(
            testScope = this,
            isHintPending = false,
        )
        runCurrent()
    }
}
