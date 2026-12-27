package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseVersionType
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeState
import kotlinx.serialization.Serializable

// Why: date is null for a version whose day isn't known, and hasPage false for one GitHub has no page of yet.
@Serializable
internal data class ReleaseState(
    val version: String,
    val type: ReleaseVersionType,
    val date: RelativeTimeState?,
    val hasPage: Boolean,
    val changes: List<String>,
)
