package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.feature.read.fixture.ReadSelectionReader
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadSelectionHandlerPromptsTest {
    private lateinit var reader: ReadSelectionReader

    @Test
    fun `GIVEN a hint never seen WHEN nothing is selected THEN it can be shown`() = runTest {
        // Given
        prepareScenario(isHintPending = true)

        // When
        val prompts = reader.getPrompts()

        // Then
        assertTrue(prompts.isHintShowable)
    }

    @Test
    fun `GIVEN a hint already seen WHEN nothing is selected THEN it is not shown`() = runTest {
        // Given
        prepareScenario(isHintPending = false)

        // When
        val prompts = reader.getPrompts()

        // Then
        assertFalse(prompts.isHintShowable)
    }

    @Test
    fun `GIVEN a pending hint WHEN dismissing it THEN it goes away`() = runTest {
        // Given
        prepareScenario(isHintPending = true)

        // When
        reader.onEvent(ReadPhraseUiEvent.OnPhraseHintDismissClick)
        runCurrent()

        // Then
        assertFalse(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a pending hint WHEN a verse is selected THEN hides it only during the selection`() = runTest {
        // Given
        prepareScenario(isHintPending = true)
        reader.toggleVerse(1)
        val duringSelection = reader.getPrompts()

        // When
        reader.handler.clear()

        // Then
        assertFalse(duringSelection.isHintShowable)
        assertTrue(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a pending hint WHEN holding a word THEN it does not return after the selection`() = runTest {
        // Given
        prepareScenario(isHintPending = true)

        // When
        reader.hold(
            verseNumber = 1,
            word = "God",
        )
        runCurrent()
        reader.handler.clear()

        // Then
        assertFalse(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a pending hint WHEN dragging over words THEN it does not return after the selection`() = runTest {
        // Given
        prepareScenario(isHintPending = true)

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "the",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )
        runCurrent()
        reader.handler.clear()

        // Then
        assertFalse(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a pending hint WHEN tapping a highlight THEN it returns after the selection`() = runTest {
        // Given
        prepareScenario(isHintPending = true)

        // When
        reader.tap(
            verseNumber = 2,
            word = "earth",
        )
        runCurrent()
        reader.handler.clear()

        // Then
        assertTrue(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a phrase opened by its highlight WHEN dragging over words THEN the hint does not return`() = runTest {
        // Given
        prepareScenario(isHintPending = true)
        reader.tap(
            verseNumber = 2,
            word = "earth",
        )

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )
        runCurrent()
        reader.handler.clear()

        // Then
        assertFalse(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a stylus notice WHEN holding a word THEN the notice leaves with its undo`() = runTest {
        // Given
        prepareScenario(isHintPending = false)
        reader.strokeWithStylus(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )
        runCurrent()

        // When
        reader.hold(
            verseNumber = 1,
            word = "created",
        )
        reader.onEvent(ReadPhraseUiEvent.OnPhraseHighlightUndoClick)
        runCurrent()

        // Then
        assertNull(reader.getPrompts().highlightNotice)
        assertFalse(reader.phraseHighlights.getHighlightedQuotes().isEmpty())
    }

    @Test
    fun `GIVEN a stroke still being written WHEN a verse is selected THEN its notice does not show`() = runTest {
        // Given
        prepareScenario(isHintPending = false)
        reader.strokeWithStylus(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )

        // When
        reader.toggleVerse(2)
        runCurrent()

        // Then
        assertNull(reader.getPrompts().highlightNotice)
        assertFalse(reader.phraseHighlights.getHighlightedQuotes().isEmpty())
    }

    @Test
    fun `GIVEN a pending hint WHEN holding a place with no word THEN it is still pending`() = runTest {
        // Given
        prepareScenario(isHintPending = true)

        // When
        reader.hold(
            verseNumber = 3,
            word = "—",
        )
        runCurrent()

        // Then
        assertTrue(reader.getPrompts().isHintShowable)
    }

    @Test
    fun `GIVEN a pending hint WHEN a stylus notice shows THEN hides it only until the notice leaves`() = runTest {
        // Given
        prepareScenario(isHintPending = true)
        reader.strokeWithStylus(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )
        runCurrent()
        val duringNotice = reader.getPrompts()

        // When
        reader.onEvent(ReadPhraseUiEvent.OnPhraseHighlightNoticeDismiss)

        // Then
        assertNotNull(duringNotice.highlightNotice)
        assertFalse(duringNotice.isHintShowable)
        val afterNotice = reader.getPrompts()
        assertNull(afterNotice.highlightNotice)
        assertTrue(afterNotice.isHintShowable)
    }

    @Test
    fun `GIVEN nothing selected WHEN stroking with the stylus THEN highlights the whole words without selecting`() =
        runTest {
            // Given
            prepareScenario(isHintPending = false)

            // When
            reader.strokeWithStylus(
                start = reader.positionInside(
                    verseNumber = 1,
                    word = "beginning",
                ),
                end = reader.positionInside(
                    verseNumber = 1,
                    word = "God",
                ),
            )
            runCurrent()

            // Then
            assertEquals(
                expected = listOf<Pair<String, HighlightColor>>(
                    "beginning God" to HighlightColor.Preset(PresetHighlightColor.GREEN),
                ),
                actual = reader.phraseHighlights.getHighlightedQuotes(),
            )
            assertNull(reader.selection)
            assertTrue(reader.commands.isEmpty())
        }

    @Test
    fun `GIVEN a stylus stroke WHEN undoing it THEN takes the highlight back`() = runTest {
        // Given
        prepareScenario(isHintPending = false)
        reader.strokeWithStylus(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )
        runCurrent()

        // When
        reader.onEvent(ReadPhraseUiEvent.OnPhraseHighlightUndoClick)
        runCurrent()

        // Then
        assertTrue(reader.phraseHighlights.getHighlightedQuotes().isEmpty())
        assertNull(reader.getPrompts().highlightNotice)
    }

    @Test
    fun `GIVEN nothing selected WHEN stroking where there is no word THEN highlights nothing`() = runTest {
        // Given
        prepareScenario(isHintPending = false)

        // When
        reader.strokeWithStylus(
            start = reader.positionInside(
                verseNumber = 3,
                word = "—",
            ),
            end = reader.positionInside(
                verseNumber = 3,
                word = "—",
            ),
        )
        runCurrent()

        // Then
        assertTrue(reader.phraseHighlights.getHighlightedQuotes().isEmpty())
        assertNull(reader.getPrompts().highlightNotice)
    }

    private fun TestScope.prepareScenario(isHintPending: Boolean) {
        reader = ReadSelectionReader(
            testScope = this,
            isHintPending = isHintPending,
        )
        runCurrent()
    }
}
