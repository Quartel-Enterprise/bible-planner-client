package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteStrokeMapper
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool

internal fun strokePoint(
    positionX: Double,
    positionY: Double,
    timeOffsetMillis: Long = 0L,
): NoteStrokePoint = NoteStrokePoint(
    positionX = positionX,
    positionY = positionY,
    timeOffsetMillis = timeOffsetMillis,
    tipWidth = null,
    tipHeight = null,
    tipOpacity = null,
    touchForce = null,
    penAzimuth = null,
    penAltitude = null,
)

internal fun penStroke(
    strokePoints: List<NoteStrokePoint> = listOf(
        strokePoint(
            positionX = 1.0,
            positionY = 2.0,
        ),
        strokePoint(
            positionX = 3.5,
            positionY = 4.25,
            timeOffsetMillis = 8L,
        ),
    ),
    curveKind: NoteStrokeCurveKind = NoteStrokeCurveKind.SPLINE_CONTROL_POINTS,
): NoteStroke = NoteStroke(
    strokeTool = NoteStrokeTool.PEN,
    inkColor = null,
    lineWidth = 2.5,
    curveKind = curveKind,
    strokePoints = strokePoints,
)

internal fun noteDrawing(strokes: List<NoteStroke> = listOf(penStroke())): NoteDrawing = NoteDrawing(
    canvasWidth = 360.0,
    canvasHeight = 240.0,
    strokes = strokes,
)

internal fun drawingText(updatedAt: Long): String = NoteDrawingCodec(NoteStrokeMapper()).encode(
    drawing = noteDrawing(),
    updatedAtEpochMillis = updatedAt,
)

internal fun drawingFile(
    noteId: String,
    updatedAt: Long,
    status: NoteDrawingFileStatus,
): NoteDrawingFile = NoteDrawingFile(
    noteId = noteId,
    updatedAtEpochMillis = updatedAt,
    status = status,
)

internal fun drawnNoteEntity(
    id: String,
    drawingUpdatedAt: Long?,
    updatedAt: Long,
    isDeleted: Boolean = false,
    isPendingSync: Boolean = false,
): VerseNoteEntity = VerseNoteEntity(
    id = id,
    bibleVersionId = "ACF",
    bookId = "ROM",
    chapterNumber = 8,
    text = "",
    drawingUpdatedAtEpochMillis = drawingUpdatedAt,
    isDeleted = isDeleted,
    createdAtEpochMillis = 1L,
    updatedAtEpochMillis = updatedAt,
    isPendingSync = isPendingSync,
)
