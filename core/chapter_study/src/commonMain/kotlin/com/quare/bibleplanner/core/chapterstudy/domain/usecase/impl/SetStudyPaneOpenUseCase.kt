package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterstudy.domain.repository.StudyPaneRepository
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.SetStudyPaneOpen
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class SetStudyPaneOpenUseCase(
    private val repository: StudyPaneRepository,
) : SetStudyPaneOpen {
    // Why: a full disk only loses the choice; it must not take the reader down.
    override suspend fun invoke(isOpen: Boolean) {
        suspendRunCatching { repository.setOpen(isOpen) }
            .onFailure { error -> Logger.e(error) { "Failed to keep whether the study pane is open" } }
    }
}
