package com.quare.bibleplanner.watch.startup

import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class InitializeWatchContent(
    private val seedWatchContent: SeedWatchContent,
    private val keepWatchSynced: KeepWatchSynced,
    private val observeSync: ObserveSync,
) {
    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            seedWatchContent()
            launch { keepWatchSynced() }
            launch { observeSync() }
        }
    }
}
