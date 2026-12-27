package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal enum class StageElementKind {
    Title,
    Quote,
    Grid,
    List,
    EndCard,
}
