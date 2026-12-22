package com.quare.bibleplanner.android.notedrawing

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool

internal fun createNoteStroke(
    strokePoints: List<NoteStrokePoint> = listOf(createNoteStrokePoint()),
    lineWidth: Double = 2.0,
): NoteStroke = NoteStroke(
    strokeTool = NoteStrokeTool.PEN,
    inkColor = null,
    lineWidth = lineWidth,
    curveKind = NoteStrokeCurveKind.SAMPLES,
    strokePoints = strokePoints,
)

internal fun createNoteStrokePoint(
    positionX: Double = 0.0,
    positionY: Double = 0.0,
    timeOffsetMillis: Long = 0,
    touchForce: Double? = null,
    penAzimuth: Double? = null,
    penAltitude: Double? = null,
): NoteStrokePoint = NoteStrokePoint(
    positionX = positionX,
    positionY = positionY,
    timeOffsetMillis = timeOffsetMillis,
    tipWidth = null,
    tipHeight = null,
    tipOpacity = null,
    touchForce = touchForce,
    penAzimuth = penAzimuth,
    penAltitude = penAltitude,
)

internal fun createNoteDrawing(vararg strokes: NoteStroke): NoteDrawing = NoteDrawing(
    canvasWidth = 320.0,
    canvasHeight = 200.0,
    strokes = strokes.toList(),
)
