package com.quare.bibleplanner.android.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination

/*
 * Why: what an item open beside a tab's list needs: its id, so the list marks it; its route, so it can be taken off
 * the back stack; and the tab that owns it, so leaving that tab closes it.
 */
data class ListDetailPaneModel(
    val itemId: String,
    val route: NavKey,
    val ownerTab: MainNavRouteDestination,
)
