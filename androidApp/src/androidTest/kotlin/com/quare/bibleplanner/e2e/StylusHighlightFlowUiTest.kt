package com.quare.bibleplanner.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitGone
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A stylus on the native root: a stroke over the words highlights them with no panel and can be undone, a tap still is
 * a tap, and the text stays where it is under it.
 */
@OptIn(ExperimentalTestApi::class)
internal class StylusHighlightFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a chapter WHEN a stylus passes over two words THEN highlights only them`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)

        // When
        strokeOverTheFirstTwoWords()

        // Then
        awaitText(HIGHLIGHTED)
        tapTheFirstWord()
        awaitText("“WEB Gn”")
    }

    @Test
    fun `GIVEN a wide window WHEN a stylus passes over two words THEN says so and opens no panel`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.WIDE)

        // When
        strokeOverTheFirstTwoWords()

        // Then
        awaitText(HIGHLIGHTED)
        awaitGone(hasText(PHRASE_SELECTED))
    }

    @Test
    fun `GIVEN a stylus highlight WHEN undoing it THEN the words have no highlight to select`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)
        strokeOverTheFirstTwoWords()

        // When
        clickText("Undo")

        // Then
        awaitGone(hasText(HIGHLIGHTED))
        waitForIdle()
        tapTheFirstWord()
        awaitText("Genesis 1:3")
        awaitGone(hasText(PHRASE_SELECTED))
    }

    @Test
    fun `GIVEN a chapter WHEN tapping a word with a stylus THEN selects the whole verse`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)

        // When
        tapTheFirstWord()

        // Then
        awaitText("Genesis 1:3")
        awaitGone(hasText(PHRASE_SELECTED))
        clickDescription("Close")
    }

    @Test
    fun `GIVEN a chapter WHEN a stylus goes up over the verses THEN the text does not scroll`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)
        val verse = verseText(VERSE).fetchSemanticsNode()
        val before = verse.positionInRoot
        val start = verseText(VERSE).getPointInWord(offset = 1)

        // When
        verse.strokeWithStylus(
            from = start,
            to = start - Offset(
                x = 0f,
                y = verse.size.height * 2f,
            ),
        )

        // Then
        awaitText(HIGHLIGHTED)
        assertEquals(
            expected = before,
            actual = verseText(VERSE).fetchSemanticsNode().positionInRoot,
        )
    }

    @Test
    fun `GIVEN a chapter WHEN the system cancels a stroke THEN highlights nothing`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)

        // When
        strokeOverTheFirstTwoWords(isCancelled = true)

        // Then
        waitForIdle()
        awaitGone(hasText(HIGHLIGHTED))
        tapTheFirstWord()
        awaitText("Genesis 1:3")
        awaitGone(hasText(PHRASE_SELECTED))
    }

    @Test
    fun `GIVEN a short verse WHEN a stroke starts in the space after it THEN highlights nothing`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)
        val verse = verseText(VERSE)
        val afterTheText = verse.getPointInWord(offset = VERSE.length - 1) + Offset(
            x = with(density) { 60.dp.toPx() },
            y = 0f,
        )

        // When
        verse.fetchSemanticsNode().strokeWithStylus(
            from = afterTheText,
            to = verse.getPointInWord(offset = 1),
        )

        // Then
        waitForIdle()
        awaitGone(hasText(HIGHLIGHTED))
        tapTheFirstWord()
        awaitText("Genesis 1:3")
        awaitGone(hasText(PHRASE_SELECTED))
    }

    @Test
    fun `GIVEN a word held with a stylus WHEN dragging from beside its end handle THEN takes the next word in`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            holdTheFirstWord()

            // When
            val besideTheDot = Offset(
                x = with(density) { 10.dp.toPx() },
                y = 0f,
            )
            verseText(VERSE).fetchSemanticsNode().strokeWithStylus(
                from = verseText(VERSE).getPointBelowOffset(offset = "WEB".length) + besideTheDot,
                to = verseText(VERSE).getPointBelowOffset(offset = "WEB Gn".length) + besideTheDot,
            )

            // Then
            awaitText("“WEB Gn”")
            awaitGone(hasText(HIGHLIGHTED))
        }

    private fun ComposeUiTest.holdTheFirstWord() {
        val verse = verseText(VERSE)
        val point = verse.getPointInWord(offset = 1)
        verse.fetchSemanticsNode().pressStylus(at = point)
        awaitText("“WEB”")
        verseText(VERSE).fetchSemanticsNode().liftStylus(at = point)
    }

    private fun ComposeUiTest.strokeOverTheFirstTwoWords(isCancelled: Boolean = false) {
        val verse = verseText(VERSE)
        verse.fetchSemanticsNode().strokeWithStylus(
            from = verse.getPointInWord(offset = 1),
            to = verse.getPointInWord(offset = SECOND_WORD_OFFSET),
            isCancelled = isCancelled,
        )
    }

    private fun ComposeUiTest.tapTheFirstWord() {
        val verse = verseText(VERSE)
        verse.fetchSemanticsNode().tapWithStylus(at = verse.getPointInWord(offset = 1))
    }

    private suspend fun ComposeUiTest.prepareScenario(window: E2eWindow) {
        with(app) {
            launch(
                window = window,
                arrange = {},
            )
        }
        openGenesisChapterFromTheBooksTab(chapter = 1)
        awaitText(VERSE)
    }

    private companion object {
        const val VERSE = "WEB Gn 1:3"
        const val HIGHLIGHTED = "Phrase highlighted"
        const val PHRASE_SELECTED = "Phrase selected"
        const val SECOND_WORD_OFFSET = 5
    }
}
