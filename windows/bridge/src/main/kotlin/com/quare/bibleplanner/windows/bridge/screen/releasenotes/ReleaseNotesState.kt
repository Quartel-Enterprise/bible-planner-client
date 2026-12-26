package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import kotlinx.serialization.Serializable

// Why: releases are the ones of tab, which is null until they are loaded.
@Serializable
internal data class ReleaseNotesState(
    val content: ReleaseNotesContent,
    val tabs: List<ReleaseNotesTab>,
    val tab: ReleaseNotesTab?,
    val releases: List<ReleaseState>,
)
