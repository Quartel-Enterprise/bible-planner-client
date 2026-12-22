package com.quare.bibleplanner.core.chapterstudy.domain.repository

import kotlinx.coroutines.flow.Flow

// Why: whether the person keeps the pane beside the reader open, remembered on this device only.
interface StudyPaneRepository {
    fun observeIsOpen(): Flow<Boolean>

    suspend fun setOpen(isOpen: Boolean)
}
