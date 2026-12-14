package com.quare.bibleplanner.core.chapterlistening.domain.switchoff

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

/*
 * Why: once its screen closes, nothing else stops a session, so the console's switch turning a feature off mid-way
 * ends it here rather than leaving it playing with its controls hidden. One subscription feeds both the state and the
 * stop, and a value read before the remote config arrives may say off, so only a switch from on to off ends a session.
 */
fun Flow<Boolean>.observeStoppingWhenSwitchedOff(
    scope: CoroutineScope,
    hasSession: () -> Boolean,
    stop: () -> Unit,
): SharedFlow<Boolean> {
    val isEnabled = distinctUntilChanged().shareIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        replay = 1,
    )
    scope.launch {
        var wasEnabled = false
        isEnabled.collect { enabled ->
            if (wasEnabled && !enabled && hasSession()) stop()
            wasEnabled = enabled
        }
    }
    return isEnabled
}
