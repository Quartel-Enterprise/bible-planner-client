package com.quare.bibleplanner.core.model.navigation

import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Why: the main tabs are each UI's own state, which only the main screen switches, so something outside it (an episode's
 * share link opened at launch) asks for a tab here. The request stays until a main screen has applied it, so one torn
 * down before it could leaves it to the next.
 */
class MainTabRequests {
    val pending: StateFlow<MainNavRouteDestination?>
        field = MutableStateFlow<MainNavRouteDestination?>(null)

    fun request(tab: MainNavRouteDestination) {
        pending.value = tab
    }

    // Why: clears only the tab applied, so a newer request made meanwhile still waits.
    fun markApplied(tab: MainNavRouteDestination) {
        pending.compareAndSet(tab, null)
    }
}
