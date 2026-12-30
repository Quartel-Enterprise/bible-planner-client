package com.quare.bibleplanner.core.provider.analytics.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

// Why: lets another module follow what happens anywhere in the app without every screen reporting to it.
class TrackedEventNames {
    // Why: no limit, since a name dropped while the main thread is busy can be a failure the person saw.
    val names: SharedFlow<String>
        field = MutableSharedFlow<String>(extraBufferCapacity = Int.MAX_VALUE)

    fun onEventTracked(name: String) {
        names.tryEmit(name)
    }
}
