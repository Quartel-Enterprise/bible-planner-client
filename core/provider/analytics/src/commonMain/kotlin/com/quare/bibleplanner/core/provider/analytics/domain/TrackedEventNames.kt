package com.quare.bibleplanner.core.provider.analytics.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

// Why: lets another module follow what happens anywhere in the app without every screen reporting to it.
class TrackedEventNames {
    val names: SharedFlow<String>
        field = MutableSharedFlow<String>(extraBufferCapacity = PENDING_NAMES)

    fun onEventTracked(name: String) {
        names.tryEmit(name)
    }

    private companion object {
        const val PENDING_NAMES = 64
    }
}
