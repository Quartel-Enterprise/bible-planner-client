@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveNoteDrawing
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.koin.mp.KoinPlatform

// Why: drawing and drawingStatus are those of JsVerseNoteState.
class JsNoteDrawingState internal constructor(
    val drawing: JsNoteDrawing?,
    val drawingStatus: String,
)

/*
 * Why: the small drawing of one note in the annotations list. A browser downloads a drawing once something observes it,
 * so the list makes one of these only for a row on screen, instead of the AnnotationsViewModel carrying every drawing.
 */
class NoteDrawingPresenter(
    noteId: String,
) {
    private val scope = MainScope()
    private val drawingWatcher = FlowWatcher(
        flow = KoinPlatform.getKoin().get<ObserveNoteDrawing>()(noteId),
        scope = scope,
    )

    fun observeState(onChange: (JsNoteDrawingState) -> Unit): JsWatch {
        val watch = drawingWatcher.observe { content ->
            onChange(
                JsNoteDrawingState(
                    drawing = content.drawing?.toJs(),
                    drawingStatus = content.drawingStatus.toJsKey(),
                ),
            )
        }
        return JsWatch(watch::cancel)
    }

    fun dispose() {
        scope.cancel()
    }
}
