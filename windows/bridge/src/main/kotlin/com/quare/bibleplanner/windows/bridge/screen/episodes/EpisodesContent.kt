package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: Refused is App Check not knowing this copy of the app, which another try won't solve.
@Serializable
internal enum class EpisodesContent {
    Loading,
    Loaded,
    Failed,
    Refused,
    NotPublished,
}
