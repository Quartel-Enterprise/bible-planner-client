package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.repository.StudyPaneRepository
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.SetStudyPaneOpen

internal class SetStudyPaneOpenUseCase(
    private val repository: StudyPaneRepository,
) : SetStudyPaneOpen {
    override suspend fun invoke(isOpen: Boolean) {
        repository.setOpen(isOpen)
    }
}
