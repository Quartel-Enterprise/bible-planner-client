package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchListeningOriginModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Why: a chapter played by itself has a session that doesn't say which day it was opened from, and the plan may have it in
 * more than one. The session lives as long as the process, so this does too.
 */
internal class WatchListeningOriginHolder {
    val origin: StateFlow<WatchListeningOriginModel?>
        field = MutableStateFlow<WatchListeningOriginModel?>(null)

    fun set(origin: WatchListeningOriginModel) {
        this.origin.value = origin
    }
}
