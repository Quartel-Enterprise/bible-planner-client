package com.quare.bibleplanner.android.navigation

import androidx.compose.runtime.compositionLocalOf
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

/*
 * Why: on a wide and tall window a preference or the account opens in a panel beside the Profile tab instead of a
 * sheet over it, as in the system's Settings. The entry names its own route, so the list can mark the row that is
 * open and take it off the back stack before opening another.
 */
object ProfileDetailPaneKey : NavMetadataKey<NavKey>

fun getProfileDetailPane(route: NavKey): Map<String, Any> = metadata { put(ProfileDetailPaneKey, route) }

// Why: the route open in the panel beside the Profile tab, null when none is.
val LocalProfilePanelRoute = compositionLocalOf<NavKey?> { null }
