package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import kotlinx.serialization.Serializable

/*
 * Why: theme is null while it loads. Syncing needs an account, so it is never on without one. isCoverAnimationsOn is null
 * until the setting is read, and then the dialog has no switch for them.
 */
@Serializable
internal data class ThemeState(
    val theme: Theme?,
    val themes: List<Theme>,
    val contrast: ContrastType,
    val isSyncOn: Boolean,
    val isCoverAnimationsOn: Boolean?,
)
