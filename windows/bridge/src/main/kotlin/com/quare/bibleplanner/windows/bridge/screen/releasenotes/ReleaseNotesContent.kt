package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import kotlinx.serialization.Serializable

@Serializable
internal enum class ReleaseNotesContent {
    Loading,
    Loaded,

    // Why: no version has come out on Windows after the first one, so there is nothing to tell yet.
    FirstVersion,
    Failed,
}
