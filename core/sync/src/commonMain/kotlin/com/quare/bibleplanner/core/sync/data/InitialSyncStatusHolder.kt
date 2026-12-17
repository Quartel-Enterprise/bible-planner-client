package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveInitialSyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class InitialSyncStatusHolder : ObserveInitialSyncStatus {
    private val status = MutableStateFlow(InitialSyncStatus.IDLE)

    override fun invoke(): StateFlow<InitialSyncStatus> = status.asStateFlow()

    fun update(newStatus: InitialSyncStatus) {
        status.value = newStatus
    }
}
