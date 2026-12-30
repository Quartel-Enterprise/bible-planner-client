package com.quare.bibleplanner.core.watch.presentation

import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.WatchOutputModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn

internal class WatchOutputFlows(
    watchAudioOutput: WatchAudioOutput,
    coroutineScope: CoroutineScope,
) {
    // Why: shared, since each collector registers its own callbacks with the system.
    val isReady: Flow<Boolean> = watchAudioOutput
        .observeIsReady()
        .shareIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(),
            replay = 1,
        )

    /*
     * Why: only for the screen. What waits for an output reads isReady, and the screen starts without a name, since the
     * system may take long to give one.
     */
    val output: Flow<WatchOutputModel> = combine(
        isReady,
        watchAudioOutput.observeDevice().onStart { emit(null) },
        ::WatchOutputModel,
    )
}
