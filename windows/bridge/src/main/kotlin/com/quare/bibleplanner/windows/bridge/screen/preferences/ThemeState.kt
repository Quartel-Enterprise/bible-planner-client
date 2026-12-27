package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import kotlinx.serialization.Serializable

// Why: theme is null while it loads. Syncing needs an account, so it is never on without one.
@Serializable
internal data class ThemeState(
    val theme: Theme?,
    val themes: List<Theme>,
    val contrast: ContrastType,
    val isSyncOn: Boolean,
)
