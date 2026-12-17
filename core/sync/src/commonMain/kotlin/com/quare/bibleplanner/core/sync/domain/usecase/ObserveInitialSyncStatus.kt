package com.quare.bibleplanner.core.sync.domain.usecase

import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import kotlinx.coroutines.flow.StateFlow

fun interface ObserveInitialSyncStatus {
    operator fun invoke(): StateFlow<InitialSyncStatus>
}
