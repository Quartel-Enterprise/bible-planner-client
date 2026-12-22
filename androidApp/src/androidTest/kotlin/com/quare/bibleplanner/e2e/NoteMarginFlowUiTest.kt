package com.quare.bibleplanner.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitGone
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.click
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import com.quare.bibleplanner.e2e.harness.turnOnRemoteConfig
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * The margin for notes beside the text on a tablet: a stylus writes in a verse's cell, a finger only scrolls or opens
 * the note, and the margin gives its place to the study while that is open.
 */
@OptIn(ExperimentalTestApi::class)
internal class NoteMarginFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)
    private val drawnNote = hasContentDescription("Handwritten note")
    private val verseCellMatcher = hasTestTag("note_margin_$VERSE_NUMBER")

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a verse without notes WHEN writing beside it with a stylus THEN the note is there on reopening`() =
        runComposeUiTest {
            // Given
            prepareScenario(noteCount = 0)

            // When
            writeBesideTheVerse()
            awaitNode(drawnNote)
            // The editor opens on the drawing only once the note is saved, which a tap does at once.
            openTheNote()
            clickDescription("Close")
            clickDescription("Back")
            openChapterOfTheOpenBook(chapter = 1)

            // Then
            awaitNode(drawnNote)
        }

    @Test
    fun `GIVEN the margin WHEN a finger slides over it THEN scrolls the chapter and writes nothing`() =
        runComposeUiTest {
            // Given
            prepareScenario(noteCount = 0)
            val before = verseCell().positionInRoot

            // When
            awaitNode(verseCellMatcher).performTouchInput {
                swipe(
                    start = center,
                    end = center - Offset(
                        x = 0f,
                        y = height * 2f,
                    ),
                )
            }

            // Then
            waitForIdle()
            awaitGone(drawnNote)
            assertNotEquals(
                illegal = before,
                actual = verseCell().positionInRoot,
            )
        }

    @Test
    fun `GIVEN a typed note WHEN tapping it in the margin THEN opens it`() = runComposeUiTest {
        // Given
        prepareScenario(noteCount = 1)

        // When
        clickText(NOTE)

        // Then
        awaitNode(hasSetTextAction() and hasText(NOTE))
    }

    @Test
    fun `GIVEN a free user with all the free notes WHEN writing beside another verse THEN offers Pro and drops it`() =
        runComposeUiTest {
            // Given
            prepareScenario(noteCount = FREE_NOTE_COUNT)

            // When
            writeBesideTheVerse()

            // Then
            awaitText("Upgrade to Pro")
            clickText("Cancel")
            awaitGone(drawnNote)
        }

    @Test
    fun `GIVEN the margin WHEN opening and closing the study THEN gives it its place and takes it back`() =
        runComposeUiTest {
            // Given
            prepareScenario(noteCount = 0)

            // When
            clickDescription("Side panel")

            // Then
            awaitGone(hasText(MARGIN_LABEL))
            clickDescription("Side panel")
            awaitText(MARGIN_LABEL)
        }

    @Test
    fun `GIVEN a note taller than its verse WHEN selecting a verse below THEN that verse stays where it was`() =
        runComposeUiTest {
            // Given
            prepareScenario(noteCount = 0)
            val before = lowerVerse().positionInRoot
            writeTallNoteBesideTheVerse()
            waitUntil { lowerVerse().positionInRoot != before }
            val belowTheNote = lowerVerse().positionInRoot.y

            // When
            // At its first letters, since the pen's bar floats over the middle of the text.
            awaitNode(hasText(LOWER_VERSE)).performTouchInput {
                click(
                    centerLeft + Offset(
                        x = 20f,
                        y = 0f,
                    ),
                )
            }

            // Then
            awaitGone(hasText(MARGIN_LABEL))
            waitForIdle()
            assertEquals(
                expected = belowTheNote,
                actual = lowerVerse().positionInRoot.y,
                absoluteTolerance = 1f,
            )
        }

    @Test
    fun `GIVEN the margin WHEN a stylus slides from its label THEN does not scroll the chapter`() = runComposeUiTest {
        // Given
        prepareScenario(noteCount = 0)
        val label = awaitNode(hasText(MARGIN_LABEL)).fetchSemanticsNode()
        val before = verseCell().positionInRoot

        // When
        label.strokeWithStylus(
            from = Offset(
                x = label.size.width / 2f,
                y = label.size.height / 2f,
            ),
            to = Offset(
                x = label.size.width / 2f,
                y = -label.size.height * 5f,
            ),
        )

        // Then
        waitForIdle()
        assertEquals(
            expected = before,
            actual = verseCell().positionInRoot,
        )
    }

    private fun ComposeUiTest.lowerVerse(): SemanticsNode = awaitNode(hasText(LOWER_VERSE)).fetchSemanticsNode()

    private fun ComposeUiTest.writeTallNoteBesideTheVerse() {
        val cell = verseCell()
        val middle = cell.size.width / 2f
        cell.strokeWithStylus(
            from = Offset(
                x = middle,
                y = cell.size.height / 2f,
            ),
            to = Offset(
                x = middle,
                y = cell.size.height * 3f,
            ),
        )
    }

    private fun ComposeUiTest.verseCell(): SemanticsNode = awaitNode(verseCellMatcher).fetchSemanticsNode()

    private fun ComposeUiTest.writeBesideTheVerse() {
        val cell = verseCell()
        val middle = cell.size.height / 2f
        cell.strokeWithStylus(
            from = Offset(
                x = cell.size.width * 0.4f,
                y = middle,
            ),
            to = Offset(
                x = cell.size.width * 0.8f,
                y = middle,
            ),
        )
    }

    private fun ComposeUiTest.openTheNote() {
        click(drawnNote and hasAnyAncestor(verseCellMatcher))
        awaitNode(hasContentDescription("Writing area"))
    }

    private suspend fun Koin.typeNotes(noteCount: Int) {
        val saveVerseNote = get<SaveVerseNote>()
        (1..noteCount).forEach { noteIndex ->
            saveVerseNote(
                noteId = null,
                chapter = ChapterRef(
                    bibleVersionId = "WEB",
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
                verseNumbers = listOf(VERSE_NUMBER + noteIndex),
                text = NOTE,
                drawingEdit = NoteDrawingEdit.Keep,
            )
        }
    }

    private suspend fun ComposeUiTest.prepareScenario(noteCount: Int) {
        with(app) {
            launch(
                window = E2eWindow.TABLET,
                arrange = {
                    turnOnRemoteConfig(NOTES_LIMIT_KEY)
                    typeNotes(noteCount)
                },
            )
        }
        openGenesisChapterFromTheBooksTab(chapter = 1)
        awaitText(MARGIN_LABEL)
    }

    private companion object {
        const val VERSE_NUMBER = 3
        const val LOWER_VERSE = "WEB Gn 1:4"
        const val NOTE = "Light on the first day"
        const val MARGIN_LABEL = "MARGIN"
        const val FREE_NOTE_COUNT = 3
        const val NOTES_LIMIT_KEY = "verse_notes_limit_enabled"
    }
}
