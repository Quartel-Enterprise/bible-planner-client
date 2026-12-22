package com.quare.bibleplanner.core.verseannotations.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Why: the note's object in Storage, documented in docs/architecture/note-drawing-format.md. updatedAt repeats the row's
 * drawing_updated_at: the row and the object are written one after the other, and only it tells whether they match.
 */
@Serializable
internal data class NoteDrawingDto(
    @SerialName("version") val version: Int,
    @SerialName("updated_at") val updatedAtEpochMillis: Long,
    @SerialName("canvas_width") val canvasWidth: Double,
    @SerialName("canvas_height") val canvasHeight: Double,
    @SerialName("strokes") val strokes: List<NoteStrokeDto>,
)
