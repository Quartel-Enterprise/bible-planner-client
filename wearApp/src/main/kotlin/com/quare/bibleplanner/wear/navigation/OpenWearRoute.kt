package com.quare.bibleplanner.wear.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

// Why: a second quick tap would open the same screen twice, and leaving it would take two swipes.
internal fun NavBackStack<NavKey>.open(route: WearRoute) {
    if (route !in this) add(route)
}
