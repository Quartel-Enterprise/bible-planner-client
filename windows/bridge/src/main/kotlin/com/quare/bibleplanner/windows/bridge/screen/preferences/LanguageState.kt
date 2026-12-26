package com.quare.bibleplanner.windows.bridge.screen.preferences

import kotlinx.serialization.Serializable

// Why: the languages by their tag, such as "pt-BR". Syncing needs an account, so it is never on without one.
@Serializable
internal data class LanguageState(
    val locale: String,
    val locales: List<String>,
    val isSyncOn: Boolean,
)
