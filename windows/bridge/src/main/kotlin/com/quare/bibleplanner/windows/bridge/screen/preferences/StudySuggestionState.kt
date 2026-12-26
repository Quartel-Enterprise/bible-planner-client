package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import kotlinx.serialization.Serializable

// Why: isEnabled and mode are null while they load.
@Serializable
internal data class StudySuggestionState(
    val isEnabled: Boolean?,
    val mode: StudySuggestionMode?,
    val isSyncOn: Boolean,
)
