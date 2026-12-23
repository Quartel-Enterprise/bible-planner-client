package com.quare.bibleplanner.watch.sync

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult

internal data class WatchSyncEnd(
    val request: Int,
    val result: SyncOnceResult,
)
