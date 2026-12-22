package com.quare.bibleplanner.feature.verse.addnote.fake

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote

internal val testChapter = ChapterRef(
    bibleVersionId = "ACF",
    bookId = BookId.GEN,
    chapterNumber = 3,
)

internal fun noteDrawing(strokeCount: Int): NoteDrawing = NoteDrawing(
    canvasWidth = 360.0,
    canvasHeight = 240.0,
    strokes = List(strokeCount) { index -> penStroke(index.toDouble()) },
)

internal fun drawingContent(
    status: NoteDrawingStatus,
    drawing: NoteDrawing? = null,
): NoteDrawingContent = NoteDrawingContent(
    drawingStatus = status,
    drawing = drawing,
)

internal fun verseNote(
    id: String = "note-1",
    verseNumbers: List<Int> = listOf(1, 2),
    text: String = "Texto original",
    drawingUpdatedAt: Long? = null,
): VerseNote = VerseNote(
    id = id,
    chapter = testChapter,
    verseNumbers = verseNumbers,
    text = text,
    drawingUpdatedAtEpochMillis = drawingUpdatedAt,
    createdAtEpochMillis = 0L,
    updatedAtEpochMillis = drawingUpdatedAt ?: 0L,
)

internal fun typedMarginNote(
    id: String = "note-1",
    verseNumbers: List<Int> = listOf(1, 2),
): MarginNote = MarginNote(
    verseNote = verseNote(
        id = id,
        verseNumbers = verseNumbers,
    ),
    drawingContent = drawingContent(NoteDrawingStatus.NONE),
)

internal fun drawnMarginNote(
    drawing: NoteDrawing,
    id: String = "note-1",
    verseNumbers: List<Int> = listOf(1, 2),
    text: String = "Texto original",
    drawingUpdatedAt: Long = 1L,
): MarginNote = MarginNote(
    verseNote = verseNote(
        id = id,
        verseNumbers = verseNumbers,
        text = text,
        drawingUpdatedAt = drawingUpdatedAt,
    ),
    drawingContent = drawingContent(
        status = NoteDrawingStatus.READY,
        drawing = drawing,
    ),
)

private fun penStroke(offset: Double): NoteStroke = NoteStroke(
    strokeTool = NoteStrokeTool.PEN,
    inkColor = null,
    lineWidth = 2.5,
    curveKind = NoteStrokeCurveKind.SAMPLES,
    strokePoints = listOf(
        NoteStrokePoint(
            positionX = offset,
            positionY = offset,
            timeOffsetMillis = 0L,
            tipWidth = null,
            tipHeight = null,
            tipOpacity = null,
            touchForce = null,
            penAzimuth = null,
            penAltitude = null,
        ),
    ),
)
