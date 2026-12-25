package com.quare.bibleplanner.windows.bridge.screen.app

import kotlinx.serialization.Serializable

/*
 * Why: what every screen of the app follows. The book names are bundled strings of the shared code, in the app's
 * language, so C# keeps no copy of the 66 names. bookNames is keyed by the BookId name.
 */
@Serializable
internal data class AppState(
    val theme: String,
    val locale: String,
    val bookNames: Map<String, String>,
)
