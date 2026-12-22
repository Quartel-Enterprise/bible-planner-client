package com.quare.bibleplanner.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayNotesUseCase
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitGone
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.click
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * A verse note on the native root: save a note on a verse, reopen the chapter, see it again; the free-notes limit
 * offers Pro. The note is a bottom sheet, not a dialog, so its Save is the one in the same window as the note's text
 * field (the verse selection panel has a Save of its own), and the day lists a chapter as one "Genesis 1" headline.
 */
@OptIn(ExperimentalTestApi::class)
internal class VerseNoteFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)
    private val writingArea = hasContentDescription("Writing area")

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a chapter WHEN saving a verse note and reopening the chapter THEN shows the note again`() =
        runComposeUiTest {
            // Given
            prepareScenario(
                window = E2eWindow.PORTRAIT,
                arrange = {},
            )

            // When
            saveANoteAndReopenTheChapter()

            // Then
            awaitNode(hasSetTextAction() and hasText(NOTE))
        }

    @Test
    fun `GIVEN a wide window WHEN saving a verse note and reopening the chapter THEN shows the note again`() =
        runComposeUiTest {
            // Given
            prepareScenario(
                window = E2eWindow.WIDE,
                arrange = {},
            )

            // When
            saveANoteAndReopenTheChapter()

            // Then
            awaitNode(hasSetTextAction() and hasText(NOTE))
        }

    @Test
    fun `GIVEN a chapter WHEN saving a note written by hand and reopening the chapter THEN goes on from the drawing`() =
        runComposeUiTest {
            // Given
            prepareScenario(
                window = E2eWindow.PORTRAIT,
                arrange = {},
            )
            openANewNoteByHand()

            // When
            drawAStroke()
            click(hasText("Save") and hasAnyAncestor(hasAnyDescendant(writingArea)))
            awaitGone(writingArea)
            clickDescription("Close")
            clickDescription("Back")
            openTheFirstChapter()
            clickDescription("Open handwritten note")

            // Then
            awaitNode(writingArea)
            awaitGone(hasText(EMPTY_CANVAS_HINT))
            awaitNode(hasText("Clear") and isEnabled())
        }

    @Test
    fun `GIVEN a stroke WHEN undoing redoing and erasing it THEN empties the canvas and brings the stroke back`() =
        runComposeUiTest {
            // Given
            prepareScenario(
                window = E2eWindow.PORTRAIT,
                arrange = {},
            )
            openANewNoteByHand()
            drawAStroke()

            // When
            clickDescription("Undo")
            awaitText(EMPTY_CANVAS_HINT)
            clickDescription("Redo")
            awaitGone(hasText(EMPTY_CANVAS_HINT))
            clickDescription("Eraser")
            swipeOnTheCanvas()

            // Then
            awaitText(EMPTY_CANVAS_HINT)
        }

    @Test
    fun `GIVEN a stroke WHEN clearing the canvas THEN asks first and keeps it on cancel`() = runComposeUiTest {
        // Given
        prepareScenario(
            window = E2eWindow.PORTRAIT,
            arrange = {},
        )
        openANewNoteByHand()
        drawAStroke()

        // When
        clickText("Clear")
        clickText("Cancel")

        // Then
        awaitGone(hasText(EMPTY_CANVAS_HINT))
        clickText("Clear")
        click(hasText("Clear") and hasAnySibling(hasText("Cancel")))
        awaitText(EMPTY_CANVAS_HINT)
    }

    @Test
    fun `GIVEN a free user with notes on as many days as allowed WHEN writing on another day THEN offers Pro`() =
        runComposeUiTest {
            // Given
            prepareScenario(
                window = E2eWindow.PORTRAIT,
                arrange = { writeDayNotesUpToTheFreeLimit() },
            )

            // When
            click(planDayRow(globalDayIndex = 1))
            click(hasSetTextAction())

            // Then
            awaitText("Upgrade to Pro")
        }

    private fun ComposeUiTest.saveANoteAndReopenTheChapter() {
        click(planDayRow(globalDayIndex = 1))
        openTheFirstChapter()
        clickText(VERSE)
        clickText("Note")
        awaitNode(hasSetTextAction()).performTextInput(NOTE)
        click(hasText("Save") and hasAnyAncestor(hasAnyDescendant(hasSetTextAction())))
        awaitGone(hasSetTextAction() and hasText(NOTE))
        clickDescription("Close")
        clickDescription("Back")
        openTheFirstChapter()
        clickDescription("Open note")
    }

    private fun ComposeUiTest.openANewNoteByHand() {
        click(planDayRow(globalDayIndex = 1))
        openTheFirstChapter()
        clickText(VERSE)
        clickText("Note")
        clickText("By hand")
        awaitText(EMPTY_CANVAS_HINT)
    }

    private fun ComposeUiTest.drawAStroke() {
        swipeOnTheCanvas()
        awaitGone(hasText(EMPTY_CANVAS_HINT))
    }

    private fun ComposeUiTest.swipeOnTheCanvas() {
        awaitNode(writingArea).performTouchInput {
            swipe(
                start = centerLeft + Offset(
                    x = 40f,
                    y = 0f,
                ),
                end = centerRight - Offset(
                    x = 40f,
                    y = 0f,
                ),
            )
        }
    }

    private fun ComposeUiTest.openTheFirstChapter() {
        click(
            dayChapterRow(
                book = "Genesis",
                chapter = 1,
            ),
        )
        awaitText(VERSE)
    }

    private suspend fun Koin.writeDayNotesUpToTheFreeLimit() {
        val updateDayNotes = get<UpdateDayNotesUseCase>()
        (2..FREE_NOTES_DAYS + 1).forEach { dayNumber ->
            updateDayNotes(
                weekNumber = 1,
                dayNumber = dayNumber,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                notes = NOTE,
            )
        }
    }

    private suspend fun ComposeUiTest.prepareScenario(
        window: E2eWindow,
        arrange: suspend Koin.() -> Unit,
    ) {
        with(app) {
            launch(
                window = window,
                arrange = arrange,
            )
        }
    }

    private companion object {
        const val VERSE = "WEB Gn 1:3"
        const val NOTE = "Light on the first day"
        const val EMPTY_CANVAS_HINT = "Write with your finger or a stylus."
        const val FREE_NOTES_DAYS = 3
    }
}
