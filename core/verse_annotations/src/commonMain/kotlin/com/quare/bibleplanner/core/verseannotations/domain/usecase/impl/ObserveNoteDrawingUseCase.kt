package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveNoteDrawing
import kotlinx.coroutines.flow.Flow

internal class ObserveNoteDrawingUseCase(
    private val noteDrawingRepository: NoteDrawingRepository,
) : ObserveNoteDrawing {
    override fun invoke(noteId: String): Flow<NoteDrawingContent> = noteDrawingRepository.observeDrawing(noteId)
}
