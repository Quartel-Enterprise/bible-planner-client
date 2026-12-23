package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult

fun interface RefreshWatchData {
    suspend operator fun invoke(): SyncOnceResult
}
