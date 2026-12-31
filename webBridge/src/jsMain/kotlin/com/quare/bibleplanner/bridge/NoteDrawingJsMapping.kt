package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.verseannotations.domain.factory.toSampledPoints
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel

internal fun NoteDrawing.toJs(): JsNoteDrawing = JsNoteDrawing(
    width = canvasWidth,
    height = canvasHeight,
    strokes = strokes.map(NoteStroke::toJs).toTypedArray(),
)

internal fun NoteDrawingStatus.toJsKey(): String = name.lowercase()

internal fun MarginNoteUiModel.toJs(drawing: JsNoteDrawing?): JsMarginNote = JsMarginNote(
    noteId = noteId,
    firstVerseNumber = verseNumbers.first(),
    verseNumbers = verseNumbers.toVerseNumbersLabel(),
    text = typedText,
    drawing = drawing,
    drawingStatus = drawingStatus.toJsKey(),
)

private fun NoteStroke.toJs(): JsNoteStroke {
    val points = toSampledPoints()
    return JsNoteStroke(
        isMarker = strokeTool == NoteStrokeTool.MARKER,
        color = inkColor?.toJs(),
        x = points.map { it.positionX }.toDoubleArray(),
        y = points.map { it.positionY }.toDoubleArray(),
        widths = points.map { it.tipWidth ?: lineWidth }.toDoubleArray(),
    )
}
