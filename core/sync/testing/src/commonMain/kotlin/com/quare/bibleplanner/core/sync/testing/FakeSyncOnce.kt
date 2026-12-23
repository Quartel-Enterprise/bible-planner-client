package com.quare.bibleplanner.core.sync.testing

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnce

class FakeSyncOnce(
    var result: SyncOnceResult = SyncOnceResult.COMPLETED,
) : SyncOnce {
    var callCount = 0

    override suspend fun invoke(): SyncOnceResult {
        callCount++
        return result
    }
}
