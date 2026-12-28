package com.quare.bibleplanner.windows.bridge.screen.app

import com.quare.bibleplanner.core.model.theme.ContrastType
import kotlinx.serialization.Serializable

/*
 * Why: what every screen of the app follows. The book names are bundled strings of the shared code, in the app's
 * language, so C# keeps no copy of the 66 names. bookNames is keyed by the BookId name, bookGroupTitles by the group's
 * key and testamentTitles by the BookTestament name.
 */
@Serializable
internal data class AppState(
    val theme: String,
    val contrast: ContrastType,
    val locale: String,
    val bookNames: Map<String, String>,
    val bookGroupTitles: Map<String, String>,
    val testamentTitles: Map<String, String>,
    val supportEmail: String,
)
