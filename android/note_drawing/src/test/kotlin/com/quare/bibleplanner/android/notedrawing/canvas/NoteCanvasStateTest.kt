package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.runtime.mutableStateOf
import com.quare.bibleplanner.android.notedrawing.createNoteDrawing
import com.quare.bibleplanner.android.notedrawing.createNoteStroke
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal class NoteCanvasStateTest {
    private val firstStroke = createNoteStroke(lineWidth = 1.0)
    private val secondStroke = createNoteStroke(lineWidth = 2.0)
    private lateinit var sentDrawings: MutableList<NoteDrawing>
    private lateinit var state: NoteCanvasState

    @BeforeTest
    fun setUp() {
        prepareScenario(initialDrawing = null)
    }

    @Test
    fun `GIVEN an empty canvas WHEN drawing THEN takes the size of the view and sends the drawing`() {
        // When
        state.draw(firstStroke)

        // Then
        val drawing = sentDrawings.single()
        assertEquals(listOf(firstStroke), drawing.strokes)
        assertEquals(VIEW_WIDTH, drawing.canvasWidth)
        assertEquals(VIEW_HEIGHT, drawing.canvasHeight)
    }

    @Test
    fun `GIVEN a stored drawing WHEN drawing on a taller view THEN keeps its width and its strokes and grows down`() {
        // Given
        prepareScenario(initialDrawing = createNoteDrawing(firstStroke))

        // When
        state.draw(secondStroke)

        // Then
        val drawing = sentDrawings.single()
        assertSame(firstStroke, drawing.strokes.first())
        assertEquals(320.0, drawing.canvasWidth)
        assertEquals(VIEW_HEIGHT, drawing.canvasHeight)
    }

    @Test
    fun `GIVEN two strokes WHEN undoing twice and redoing once THEN sends each step`() {
        // Given
        state.draw(firstStroke)
        state.draw(secondStroke)

        // When
        state.undo()
        state.undo()
        state.redo()

        // Then
        assertEquals(listOf(1, 2, 1, 0, 1), sentDrawings.map { it.strokes.size })
        assertTrue(state.canUndo)
        assertTrue(state.canRedo)
    }

    @Test
    fun `GIVEN an undone stroke WHEN drawing another THEN has nothing to redo`() {
        // Given
        state.draw(firstStroke)
        state.undo()

        // When
        state.draw(secondStroke)

        // Then
        assertFalse(state.canRedo)
    }

    @Test
    fun `GIVEN two strokes WHEN one pass erases both THEN one undo brings them back`() {
        // Given
        val drawing = createNoteDrawing(firstStroke, secondStroke)
        prepareScenario(initialDrawing = drawing)

        // When
        state.startErase()
        state.eraseStrokes { it === firstStroke }
        state.eraseStrokes { it === secondStroke }
        state.finishErase()

        // Then
        assertNull(state.noteDrawing)
        assertTrue(sentDrawings.single().strokes.isEmpty())
        state.undo()
        assertSame(drawing, state.noteDrawing)
    }

    @Test
    fun `GIVEN an eraser that touches nothing WHEN it lifts THEN sends nothing and has nothing to undo`() {
        // Given
        prepareScenario(initialDrawing = createNoteDrawing(firstStroke))

        // When
        state.startErase()
        state.eraseStrokes { false }
        state.finishErase()

        // Then
        assertTrue(sentDrawings.isEmpty())
        assertFalse(state.canUndo)
    }

    @Test
    fun `GIVEN two strokes sent WHEN the echo of the first arrives THEN keeps both`() {
        // Given
        state.draw(firstStroke)
        state.draw(secondStroke)

        // When
        state.onDrawingReceived(sentDrawings.first())

        // Then
        assertEquals(2, state.noteDrawing?.strokes?.size)
    }

    @Test
    fun `GIVEN an undo to an empty canvas WHEN its echo arrives THEN still has the stroke to redo`() {
        // Given
        state.draw(firstStroke)
        state.onDrawingReceived(sentDrawings.last())
        state.undo()

        // When
        state.onDrawingReceived(null)

        // Then
        assertTrue(state.canRedo)
    }

    @Test
    fun `GIVEN a drawing WHEN it is cleared from outside THEN empties the canvas and can be undone`() {
        // Given
        state.draw(firstStroke)
        val drawing = sentDrawings.last()
        state.onDrawingReceived(drawing)

        // When
        state.onDrawingReceived(null)

        // Then
        assertNull(state.noteDrawing)
        state.undo()
        assertSame(drawing, state.noteDrawing)
    }

    @Test
    fun `GIVEN an empty canvas WHEN the stored drawing arrives THEN shows it with nothing to undo`() {
        // Given
        val storedDrawing = createNoteDrawing(firstStroke)

        // When
        state.onDrawingReceived(storedDrawing)

        // Then
        assertSame(storedDrawing, state.noteDrawing)
        assertFalse(state.canUndo)
        assertTrue(sentDrawings.isEmpty())
    }

    @Test
    fun `GIVEN the hand erased a stroke WHEN the pen takes over THEN brings the stroke back and sends nothing`() {
        // Given
        val drawing = createNoteDrawing(firstStroke)
        prepareScenario(initialDrawing = drawing)
        state.startErase()
        state.eraseStrokes { true }

        // When
        state.cancelErase()
        state.finishErase()

        // Then
        assertSame(drawing, state.noteDrawing)
        assertFalse(state.canUndo)
        assertTrue(sentDrawings.isEmpty())
    }

    @Test
    fun `GIVEN an eraser pass WHEN a newer stored drawing arrives before it lifts THEN sends what it erased`() {
        // Given
        prepareScenario(initialDrawing = createNoteDrawing(firstStroke))
        state.startErase()
        state.onDrawingReceived(createNoteDrawing(firstStroke, secondStroke))

        // When
        state.eraseStrokes { it === secondStroke }
        state.finishErase()

        // Then
        assertEquals(listOf(firstStroke), sentDrawings.single().strokes)
        assertEquals(listOf(firstStroke), state.noteDrawing?.strokes)
    }

    @Test
    fun `GIVEN steps the view model gave back as one WHEN the drawing is emptied later THEN empties the canvas`() {
        // Given
        prepareScenario(initialDrawing = null)
        state.draw(firstStroke)
        state.undo()
        state.redo()
        state.undo()
        state.onDrawingReceived(null)
        state.redo()
        state.onDrawingReceived(sentDrawings.last())

        // When
        state.onDrawingReceived(null)

        // Then
        assertNull(state.noteDrawing)
    }

    @Test
    fun `GIVEN an undo and a redo nobody echoed WHEN clearing THEN empties the canvas`() {
        // Given
        prepareScenario(initialDrawing = null)
        state.draw(firstStroke)
        state.undo()
        state.redo()

        // When
        state.prepareForClear()
        state.onDrawingReceived(null)

        // Then
        assertNull(state.noteDrawing)
        assertTrue(state.canUndo)
    }

    private fun NoteCanvasState.draw(noteStroke: NoteStroke) {
        addStroke(
            noteStroke = noteStroke,
            canvasWidth = VIEW_WIDTH,
            canvasHeight = VIEW_HEIGHT,
        )
    }

    private fun prepareScenario(initialDrawing: NoteDrawing?) {
        sentDrawings = mutableListOf()
        state = NoteCanvasState(
            initialDrawing = initialDrawing,
            currentOnDrawingChange = mutableStateOf({ drawing -> sentDrawings += drawing }),
            selectedToolState = mutableStateOf(NoteCanvasTool.PEN),
            isClearUndoable = true,
            onUndoStepAdd = {},
        )
    }

    private companion object {
        const val VIEW_WIDTH = 380.0
        const val VIEW_HEIGHT = 260.0
    }
}
