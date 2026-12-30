package com.quare.bibleplanner.windows.bridge.store

import kotlinx.serialization.Serializable

// Why: nothing tells how the install ends, since Windows closes the app for it, and the app this process before it.
@Serializable
internal enum class StoreUpdateDownload {
    Downloaded,
    Declined,
    Failed,
}
