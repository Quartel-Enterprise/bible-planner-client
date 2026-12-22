package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

/*
 * Why: a margin has a canvas per note but one bar, so the canvases share the tool, and undo goes back through them in
 * the order they were written on. A canvas with steps to undo outlives its place on the screen, since the list drops
 * what scrolls away; any other goes with it, or a long reading would keep one for every verse that passed by.
 */
@Stable
class NoteCanvasGroupState<Key : Any> {
    private val selectedToolState = mutableStateOf(NoteCanvasTool.PEN)
    private val canvases = mutableMapOf<Key, NoteCanvasState>()
    private val receivedDrawings = mutableMapOf<Key, NoteDrawing?>()
    private val shownCounts = mutableMapOf<Key, Int>()
    private val undoKeys = mutableStateListOf<Key>()
    private val redoKeys = mutableStateListOf<Key>()

    // Why: counts instead of a flag, so that each use of the pen starts the bar's wait to leave again.
    var penUseCount: Int by mutableIntStateOf(0)
        private set

    val selectedTool: NoteCanvasTool by selectedToolState

    // Why: a canvas drops its steps by itself when another drawing arrives, and its keys then count for nothing.
    val canUndo: Boolean
        get() = undoKeys.any { key -> canvases[key]?.canUndo == true }

    val canRedo: Boolean
        get() = redoKeys.any { key -> canvases[key]?.canRedo == true }

    fun selectTool(tool: NoteCanvasTool) {
        selectedToolState.value = tool
        reportPenUse()
    }

    fun undo() {
        move(
            from = undoKeys,
            to = redoKeys,
            canMove = NoteCanvasState::canUndo,
            onMove = NoteCanvasState::undo,
        )
    }

    fun redo() {
        move(
            from = redoKeys,
            to = undoKeys,
            canMove = NoteCanvasState::canRedo,
            onMove = NoteCanvasState::redo,
        )
    }

    // Why: onDrawingChange is kept from the first call, so it must look up what changes later, such as the note's id.
    fun getOrCreateCanvas(
        key: Key,
        noteDrawing: NoteDrawing?,
        onDrawingChange: (NoteDrawing) -> Unit,
    ): NoteCanvasState = canvases.getOrPut(key) {
        receivedDrawings[key] = noteDrawing
        NoteCanvasState(
            initialDrawing = noteDrawing,
            currentOnDrawingChange = mutableStateOf(onDrawingChange),
            selectedToolState = selectedToolState,
            isClearUndoable = false,
            onUndoStepAdd = { addUndoStep(key) },
        )
    }

    // Why: a layout that takes another's place shows the canvas before the other lets it go, which may have dropped it.
    fun keepCanvas(
        key: Key,
        canvas: NoteCanvasState,
    ) {
        shownCounts[key] = (shownCounts[key] ?: 0) + 1
        if (canvases.put(key, canvas) == null) receivedDrawings[key] = canvas.noteDrawing
    }

    fun releaseCanvas(key: Key) {
        val shownCount = (shownCounts[key] ?: 0) - 1
        if (shownCount > 0) {
            shownCounts[key] = shownCount
            return
        }
        shownCounts.remove(key)
        if (canvases[key]?.isDisposable == true) {
            canvases.remove(key)
            receivedDrawings.remove(key)
        }
    }

    /*
     * Why: any note of the chapter brings all of them again, and one may still come as it was before the stroke just
     * made on it. Only a drawing that changed since the last time says something.
     */
    fun onDrawingsReceived(
        isReceived: (key: Key) -> Boolean,
        getDrawing: (key: Key) -> NoteDrawing?,
    ) {
        canvases.filterKeys(isReceived).forEach { (key, canvas) ->
            val drawing = getDrawing(key)
            if (drawing != receivedDrawings[key]) {
                receivedDrawings[key] = drawing
                canvas.onDrawingReceived(drawing)
            }
        }
    }

    /*
     * Why: an undo and a redo in a row may reach the view model as no change at all, so the echo of the empty canvas
     * never comes. Kept, it would make the note's deletion pass for that echo, being the same empty canvas. Call it once the canvases are still.
     */
    fun forgetEchoes() {
        canvases.values.forEach(NoteCanvasState::forgetEchoes)
    }

    // Why: strokes nobody saved leave the screen too, or they would look kept.
    fun discardDrawing(key: Key) {
        receivedDrawings[key] = null
        canvases[key]?.discard()
    }

    internal fun reportPenUse() {
        penUseCount++
    }

    private fun addUndoStep(key: Key) {
        undoKeys.add(key)
        if (undoKeys.size > MAX_UNDO_STEPS) undoKeys.removeAt(0)
        redoKeys.clear()
    }

    private fun move(
        from: MutableList<Key>,
        to: MutableList<Key>,
        canMove: (NoteCanvasState) -> Boolean,
        onMove: (NoteCanvasState) -> Unit,
    ) {
        reportPenUse()
        while (from.isNotEmpty()) {
            val key = from.removeAt(from.lastIndex)
            val canvas = canvases[key]?.takeIf(canMove) ?: continue
            onMove(canvas)
            to.add(key)
            return
        }
    }

    private companion object {
        const val MAX_UNDO_STEPS = 100
    }
}
