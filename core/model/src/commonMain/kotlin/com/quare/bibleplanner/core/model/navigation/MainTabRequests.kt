package com.quare.bibleplanner.core.model.navigation

import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/*
 * Why: the main tabs are each UI's own state, which only the main screen switches, so something outside it (an episode's
 * share link opened at launch) asks for a tab here and the main screen takes the request once, whenever it is ready.
 */
class MainTabRequests {
    private val requestChannel = Channel<MainNavRouteDestination>(Channel.CONFLATED)
    val requests: Flow<MainNavRouteDestination> = requestChannel.receiveAsFlow()

    fun request(tab: MainNavRouteDestination) {
        requestChannel.trySend(tab)
    }
}
