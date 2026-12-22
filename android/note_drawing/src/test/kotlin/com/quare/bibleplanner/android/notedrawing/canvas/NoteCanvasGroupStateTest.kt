package com.quare.bibleplanner.android.notedrawing.canvas

import com.quare.bibleplanner.android.notedrawing.createNoteDrawing
import com.quare.bibleplanner.android.notedrawing.createNoteStroke
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal class NoteCanvasGroupStateTest {
    private val firstStroke = createNoteStroke(lineWidth = 1.0)
    private val secondStroke = createNoteStroke(lineWidth = 2.0)
    private lateinit var group: NoteCanvasGroupState<String>

    @BeforeTest
    fun setUp() {
        group = NoteCanvasGroupState()
    }

    @Test
    fun `GIVEN strokes on two canvases WHEN undoing and redoing THEN follows the order they were written in`() {
        // Given
        getCanvas(FIRST_KEY).draw(firstStroke)
        getCanvas(SECOND_KEY).draw(secondStroke)

        // When
        group.undo()
        val drawingsAfterOneUndo = getDrawings()
        group.undo()
        val drawingsAfterTwoUndos = getDrawings()
        group.redo()

        // Then
        assertEquals(
            expected = listOf(listOf(firstStroke), null),
            actual = drawingsAfterOneUndo,
        )
        assertEquals(
            expected = listOf(null, null),
            actual = drawingsAfterTwoUndos,
        )
        assertEquals(
            expected = listOf(listOf(firstStroke), null),
            actual = getDrawings(),
        )
        assertTrue(group.canUndo)
        assertTrue(group.canRedo)
    }

    @Test
    fun `GIVEN an undone stroke WHEN writing on another canvas THEN can no longer be redone`() {
        // Given
        getCanvas(FIRST_KEY).draw(firstStroke)
        group.undo()

        // When
        getCanvas(SECOND_KEY).draw(secondStroke)

        // Then
        assertFalse(group.canRedo)
    }

    @Test
    fun `GIVEN strokes on two canvases WHEN the last one is discarded THEN undoes the other`() {
        // Given
        getCanvas(FIRST_KEY).draw(firstStroke)
        getCanvas(SECOND_KEY).draw(secondStroke)

        // When
        group.discardDrawing(SECOND_KEY)
        val drawingsAfterDiscard = getDrawings()
        group.undo()

        // Then
        assertEquals(
            expected = listOf(listOf(firstStroke), null),
            actual = drawingsAfterDiscard,
        )
        assertEquals(
            expected = listOf(null, null),
            actual = getDrawings(),
        )
        assertFalse(group.canUndo)
    }

    @Test
    fun `GIVEN a stored drawing WHEN it is deleted elsewhere THEN empties the canvas and leaves nothing to undo`() {
        // Given
        val storedDrawing = createNoteDrawing(firstStroke)
        val canvas = getCanvas(
            key = FIRST_KEY,
            noteDrawing = storedDrawing,
        )
        canvas.draw(secondStroke)

        // When
        receiveDrawing(null)

        // Then
        assertNull(canvas.noteDrawing)
        assertFalse(group.canUndo)
    }

    @Test
    fun `GIVEN a stroke not sent back yet WHEN the same drawings come again THEN keeps the stroke`() {
        // Given
        val storedDrawing = createNoteDrawing(firstStroke)
        val canvas = getCanvas(
            key = FIRST_KEY,
            noteDrawing = storedDrawing,
        )
        canvas.draw(secondStroke)

        // When
        receiveDrawing(storedDrawing)

        // Then
        assertEquals(listOf(firstStroke, secondStroke), canvas.noteDrawing?.strokes)
        assertTrue(group.canUndo)
    }

    @Test
    fun `GIVEN two canvases WHEN picking a tool THEN both write with it`() {
        // Given
        val canvases = listOf(getCanvas(FIRST_KEY), getCanvas(SECOND_KEY))

        // When
        group.selectTool(NoteCanvasTool.MARKER)

        // Then
        assertEquals(
            expected = listOf(NoteCanvasTool.MARKER, NoteCanvasTool.MARKER),
            actual = canvases.map { it.selectedTool },
        )
    }

    @Test
    fun `GIVEN an undo and a redo that never came back WHEN the note is deleted THEN clears its canvas`() {
        // Given
        val canvas = getCanvas(FIRST_KEY)
        canvas.draw(firstStroke)
        val drawnDrawing = canvas.noteDrawing
        receiveDrawing(drawnDrawing)
        group.undo()
        group.redo()
        group.forgetEchoes()

        // When
        receiveDrawing(null)

        // Then
        assertNull(canvas.noteDrawing)
    }

    @Test
    fun `GIVEN a canvas WHEN asking for its key again THEN gives the same one`() {
        // Given
        val canvas = getCanvas(FIRST_KEY)

        // When
        val sameCanvas = getCanvas(FIRST_KEY)

        // Then
        assertSame(canvas, sameCanvas)
    }

    @Test
    fun `GIVEN a canvas nobody wrote on WHEN it leaves the screen THEN the group lets it go`() {
        // Given
        val canvas = getCanvas(FIRST_KEY)
        keepCanvas(canvas)

        // When
        group.releaseCanvas(FIRST_KEY)

        // Then
        assertNotSame(canvas, getCanvas(FIRST_KEY))
    }

    @Test
    fun `GIVEN a canvas written on WHEN it leaves the screen THEN can still be undone`() {
        // Given
        val canvas = getCanvas(FIRST_KEY)
        keepCanvas(canvas)
        canvas.draw(firstStroke)

        // When
        group.releaseCanvas(FIRST_KEY)
        group.undo()

        // Then
        assertSame(canvas, getCanvas(FIRST_KEY))
        assertNull(canvas.noteDrawing)
    }

    @Test
    fun `GIVEN another layout about to show a canvas WHEN the first lets it go THEN both are the same one`() {
        // Given
        val canvas = getCanvas(FIRST_KEY)
        keepCanvas(canvas)

        // When
        group.releaseCanvas(FIRST_KEY)
        keepCanvas(canvas)

        // Then
        assertSame(canvas, getCanvas(FIRST_KEY))
    }

    @Test
    fun `GIVEN a stroke WHEN an equal drawing comes back as another object THEN can still be undone`() {
        // Given
        val canvas = getCanvas(FIRST_KEY)
        canvas.draw(firstStroke)

        // When
        receiveDrawing(canvas.noteDrawing?.copy())
        group.forgetEchoes()
        receiveDrawing(canvas.noteDrawing?.copy())

        // Then
        assertTrue(group.canUndo)
    }

    private fun keepCanvas(canvas: NoteCanvasState) {
        group.keepCanvas(
            key = FIRST_KEY,
            canvas = canvas,
        )
    }

    private fun receiveDrawing(noteDrawing: NoteDrawing?) {
        group.onDrawingsReceived(
            isReceived = { true },
            getDrawing = { noteDrawing },
        )
    }

    private fun getCanvas(
        key: String,
        noteDrawing: NoteDrawing? = null,
    ): NoteCanvasState = group.getOrCreateCanvas(
        key = key,
        noteDrawing = noteDrawing,
        onDrawingChange = {},
    )

    private fun getDrawings(): List<List<NoteStroke>?> =
        listOf(FIRST_KEY, SECOND_KEY).map { key -> getCanvas(key).noteDrawing?.strokes }

    private fun NoteCanvasState.draw(noteStroke: NoteStroke) {
        addStroke(
            noteStroke = noteStroke,
            canvasWidth = 300.0,
            canvasHeight = 40.0,
        )
    }

    private companion object {
        const val FIRST_KEY = "first"
        const val SECOND_KEY = "second"
    }
}
