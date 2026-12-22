package com.quare.bibleplanner.core.chapterstudy.fake

import com.quare.bibleplanner.core.chapterstudy.domain.repository.StudyPaneRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeStudyPaneRepository(
    initialIsOpen: Boolean,
) : StudyPaneRepository {
    val isOpen = MutableStateFlow(initialIsOpen)

    override fun observeIsOpen(): Flow<Boolean> = isOpen

    override suspend fun setOpen(isOpen: Boolean) {
        this.isOpen.value = isOpen
    }
}
