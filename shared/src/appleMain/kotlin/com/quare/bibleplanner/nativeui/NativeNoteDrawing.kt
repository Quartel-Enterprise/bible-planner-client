package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveNoteDrawing
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.koin.mp.KoinPlatform

/*
 * Why: the small drawing of one note in the annotations list. A drawing is read, and downloaded, once something observes
 * it, so the list makes one of these only for a row on screen instead of its ViewModel carrying every drawing.
 */
class NativeNoteDrawing
    @Throws(Exception::class)
    constructor(
        noteId: String,
    ) {
        private val scope = MainScope()

        val contentWatcher: FlowWatcher<NoteDrawingContent> = FlowWatcher(
            flow = KoinPlatform.getKoin().get<ObserveNoteDrawing>()(noteId),
            scope = scope,
        )

        fun clear() {
            scope.cancel()
        }
    }
