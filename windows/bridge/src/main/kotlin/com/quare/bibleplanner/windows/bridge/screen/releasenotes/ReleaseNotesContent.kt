package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import kotlinx.serialization.Serializable

@Serializable
internal enum class ReleaseNotesContent {
    Loading,
    Loaded,

    // Why: no version has come out on Windows after the installed one, the first, so there is nothing to tell yet.
    FirstVersion,

    // Why: the versions after the first one changed nothing on Windows.
    Empty,
    Failed,
}
