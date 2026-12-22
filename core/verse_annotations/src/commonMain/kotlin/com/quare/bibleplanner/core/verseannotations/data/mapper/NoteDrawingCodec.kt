package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.verseannotations.data.dto.NoteDrawingDto
import com.quare.bibleplanner.core.verseannotations.data.dto.NoteDrawingHeaderDto
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

internal class NoteDrawingCodec(
    private val noteStrokeMapper: NoteStrokeMapper,
) {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val unsupportedContent = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.UNSUPPORTED,
        drawing = null,
    )

    fun encode(
        drawing: NoteDrawing,
        updatedAtEpochMillis: Long,
    ): String = json.encodeToString(
        NoteDrawingDto(
            version = VERSION,
            updatedAtEpochMillis = updatedAtEpochMillis,
            canvasWidth = drawing.canvasWidth,
            canvasHeight = drawing.canvasHeight,
            // Why: a stroke without points draws nothing and no platform can rebuild it.
            strokes = drawing.strokes.filter { it.strokePoints.isNotEmpty() }.map(noteStrokeMapper::toDto),
        ),
    )

    // Why: null when the text isn't a drawing at all, such as an error page a proxy answered with.
    fun decodeUpdatedAt(text: String): Long? =
        runCatching { json.decodeFromString<NoteDrawingHeaderDto>(text).updatedAtEpochMillis }.getOrNull()

    fun decode(text: String): NoteDrawingContent = runCatching {
        // Why: a newer version may mean something else by the fields this one knows, so only its header is read.
        if (json.decodeFromString<NoteDrawingHeaderDto>(text).version > VERSION) {
            unsupportedContent
        } else {
            decodeKnownVersion(text)
        }
    }.getOrDefault(unsupportedContent)

    private fun decodeKnownVersion(text: String): NoteDrawingContent {
        val dto = json.decodeFromString<NoteDrawingDto>(text)
        return NoteDrawingContent(
            drawingStatus = NoteDrawingStatus.READY,
            drawing = NoteDrawing(
                canvasWidth = dto.canvasWidth,
                canvasHeight = dto.canvasHeight,
                strokes = dto.strokes.map(noteStrokeMapper::toDomain),
            ),
        )
    }

    private companion object {
        const val VERSION = 1
    }
}
