package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke

/*
 * Why: the canvas keeps its own drawing so a stroke never waits for the view model, which echoes each change back and
 * also changes the drawing by itself (the stored one arriving, the clear). The echoes are skipped, since an old one can
 * arrive after a newer stroke. A null drawing is an empty canvas, which takes the size of the view at its first stroke.
 */
@Stable
class NoteCanvasState internal constructor(
    private val currentOnDrawingChange: State<(NoteDrawing) -> Unit>,
    // Why: a margin takes the drawing away by itself (the note deleted, the free limit), and an undo must not bring it back.
    private val isClearUndoable: Boolean,
    private val onUndoStepAdd: () -> Unit,
    initialDrawing: NoteDrawing?,
    // Why: every cell of a margin writes with the one tool of the margin's bar.
    selectedToolState: MutableState<NoteCanvasTool>,
) {
    private val undoDrawings = mutableStateListOf<NoteDrawing?>()
    private val redoDrawings = mutableStateListOf<NoteDrawing?>()
    private val sentDrawings = ArrayDeque<NoteDrawing?>()
    private var drawingBeforeErase: NoteDrawing? = null

    var noteDrawing: NoteDrawing? by mutableStateOf(initialDrawing)
        private set

    var selectedTool: NoteCanvasTool by selectedToolState
        private set

    val canUndo: Boolean
        get() = undoDrawings.isNotEmpty()

    val canRedo: Boolean
        get() = redoDrawings.isNotEmpty()

    // Why: such a canvas holds nothing the view model couldn't give a new one.
    internal val isDisposable: Boolean
        get() = !canUndo && !canRedo && sentDrawings.isEmpty() && drawingBeforeErase == null

    fun selectTool(tool: NoteCanvasTool) {
        selectedTool = tool
    }

    fun undo() {
        moveBetween(
            from = undoDrawings,
            to = redoDrawings,
        )
    }

    fun redo() {
        moveBetween(
            from = redoDrawings,
            to = undoDrawings,
        )
    }

    // Why: the clear comes back as a null, just like the echo of an undo to the empty canvas, and must not pass for one.
    fun prepareForClear() {
        sentDrawings.clear()
    }

    internal fun forgetEchoes() {
        sentDrawings.clear()
    }

    internal fun discard() {
        sentDrawings.clear()
        undoDrawings.clear()
        redoDrawings.clear()
        drawingBeforeErase = null
        noteDrawing = null
    }

    // Why: the canvas may have grown past the size it was drawn on, never its unit, which is what its width stands for.
    internal fun addStroke(
        noteStroke: NoteStroke,
        canvasWidth: Double,
        canvasHeight: Double,
    ) {
        val previousDrawing = noteDrawing
        commit(
            previousDrawing = previousDrawing,
            newDrawing = NoteDrawing(
                canvasWidth = previousDrawing?.canvasWidth ?: canvasWidth,
                canvasHeight = maxOf(previousDrawing?.canvasHeight ?: 0.0, canvasHeight),
                strokes = previousDrawing?.strokes.orEmpty() + noteStroke,
            ),
        )
    }

    internal fun startErase() {
        drawingBeforeErase = noteDrawing
    }

    internal fun eraseStrokes(shouldErase: (NoteStroke) -> Boolean) {
        val drawing = noteDrawing ?: return
        val keptStrokes = drawing.strokes.filterNot(shouldErase)
        if (keptStrokes.size == drawing.strokes.size) return
        noteDrawing = drawing.copy(strokes = keptStrokes)
    }

    internal fun cancelErase() {
        val previousDrawing = drawingBeforeErase ?: return
        drawingBeforeErase = null
        noteDrawing = previousDrawing
    }

    // Why: one pass of the eraser is one step to undo, however many strokes it took.
    internal fun finishErase() {
        val previousDrawing = drawingBeforeErase ?: return
        drawingBeforeErase = null
        val erasedDrawing = noteDrawing ?: return
        if (erasedDrawing === previousDrawing) return
        commit(
            previousDrawing = previousDrawing,
            newDrawing = erasedDrawing,
        )
    }

    internal fun onDrawingReceived(receivedDrawing: NoteDrawing?) {
        if (receivedDrawing == noteDrawing && sentDrawings.isEmpty()) return
        // Why: the last match, since the view model's state only keeps the newest of the echoes it had no time to give.
        val echoIndex = sentDrawings.indexOfLast { sentDrawing -> sentDrawing == receivedDrawing }
        if (echoIndex >= 0) {
            repeat(echoIndex + 1) { sentDrawings.removeFirst() }
            return
        }
        sentDrawings.clear()
        // Why: a pass still under way goes on over the drawing that arrived, so what it erases from it is still sent.
        drawingBeforeErase = drawingBeforeErase?.let { receivedDrawing }
        if (receivedDrawing == null) {
            // Why: the clear asks first, but what it took can still be undone while the editor is open.
            if (isClearUndoable) noteDrawing?.let(::addUndoStep) else undoDrawings.clear()
        } else {
            undoDrawings.clear()
        }
        redoDrawings.clear()
        noteDrawing = receivedDrawing
    }

    private fun moveBetween(
        from: MutableList<NoteDrawing?>,
        to: MutableList<NoteDrawing?>,
    ) {
        if (from.isEmpty()) return
        val currentDrawing = noteDrawing
        to.add(currentDrawing)
        val targetDrawing = from.removeAt(from.lastIndex)
        noteDrawing = targetDrawing
        send(targetDrawing ?: currentDrawing?.copy(strokes = emptyList()) ?: return)
    }

    private fun commit(
        previousDrawing: NoteDrawing?,
        newDrawing: NoteDrawing,
    ) {
        addUndoStep(previousDrawing)
        onUndoStepAdd()
        redoDrawings.clear()
        noteDrawing = newDrawing.takeUnless { it.strokes.isEmpty() }
        send(newDrawing)
    }

    private fun addUndoStep(drawing: NoteDrawing?) {
        undoDrawings.add(drawing)
        if (undoDrawings.size > MAX_UNDO_STEPS) undoDrawings.removeAt(0)
    }

    // Why: the view model turns a drawing with no strokes into none, so that is the echo it brings.
    private fun send(drawing: NoteDrawing) {
        sentDrawings.addLast(drawing.takeUnless { it.strokes.isEmpty() })
        currentOnDrawingChange.value(drawing)
    }

    private companion object {
        const val MAX_UNDO_STEPS = 100
    }
}

@Composable
fun rememberNoteCanvasState(
    noteDrawing: NoteDrawing?,
    onDrawingChange: (NoteDrawing) -> Unit,
): NoteCanvasState {
    val currentOnDrawingChange = rememberUpdatedState(onDrawingChange)
    val state = remember {
        NoteCanvasState(
            initialDrawing = noteDrawing,
            currentOnDrawingChange = currentOnDrawingChange,
            selectedToolState = mutableStateOf(NoteCanvasTool.PEN),
            isClearUndoable = true,
            onUndoStepAdd = {},
        )
    }
    LaunchedEffect(state, noteDrawing) {
        state.onDrawingReceived(noteDrawing)
    }
    return state
}
