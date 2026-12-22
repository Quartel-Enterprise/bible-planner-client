package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.domain.repository.StudyPaneRepository
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.ObserveStudyPaneOpen
import kotlinx.coroutines.flow.Flow

internal class ObserveStudyPaneOpenUseCase(
    private val repository: StudyPaneRepository,
) : ObserveStudyPaneOpen {
    override fun invoke(): Flow<Boolean> = repository.observeIsOpen()
}
