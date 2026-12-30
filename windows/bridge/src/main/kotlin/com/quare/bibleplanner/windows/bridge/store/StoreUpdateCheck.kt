package com.quare.bibleplanner.windows.bridge.store

import kotlinx.serialization.Serializable

@Serializable
internal enum class StoreUpdateCheck {
    Available,
    UpToDate,
    Failed,
}
