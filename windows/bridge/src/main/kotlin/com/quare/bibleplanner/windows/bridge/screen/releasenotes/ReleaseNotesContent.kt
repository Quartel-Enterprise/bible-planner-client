package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import kotlinx.serialization.Serializable

@Serializable
internal enum class ReleaseNotesContent {
    Loading,
    Loaded,
    Failed,
}
