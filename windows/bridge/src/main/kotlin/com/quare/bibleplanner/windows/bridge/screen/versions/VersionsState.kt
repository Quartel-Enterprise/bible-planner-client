package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import kotlinx.serialization.Serializable

// Why: groups come in the order to show, empty when nothing matches the search or the filters.
@Serializable
internal data class VersionsState(
    val status: VersionsStatus,
    val failureCause: ConnectionCause?,
    val groups: List<VersionGroupState>,
    val searchQuery: String,
    val searchCorrection: SearchCorrectionState?,
    val filters: List<VersionFilterState>,
    val isSyncOn: Boolean,
)
