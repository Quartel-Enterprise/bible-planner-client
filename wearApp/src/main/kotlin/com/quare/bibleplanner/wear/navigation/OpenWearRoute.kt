package com.quare.bibleplanner.wear.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel

// Why: a second quick tap would open the same screen twice, and leaving it would take two swipes.
internal fun NavBackStack<NavKey>.open(route: WearRoute) {
    if (route !in this) add(route)
}

/*
 * Why: the watch face can ask for the player with it already open, maybe under another screen. It never opens a second one:
 * what is over it leaves, and one that shows something else gives it its place.
 */
internal fun NavBackStack<NavKey>.openPlayer(nowPlaying: WatchNowPlayingModel) {
    val route = nowPlaying.toRoute()
    val openedIndex = indexOfLast { key -> key is WearRoute.Listening || key is WearRoute.EpisodePlayer }
    if (openedIndex == -1) {
        add(route)
        return
    }
    while (lastIndex > openedIndex) removeAt(lastIndex)
    if (!last().isPlayerOf(route)) this[openedIndex] = route
}

private fun NavKey.isPlayerOf(route: WearRoute): Boolean = if (this is WearRoute.EpisodePlayer) {
    route is WearRoute.EpisodePlayer && copy(shouldResume = route.shouldResume) == route
} else {
    this == route
}

private fun WatchNowPlayingModel.toRoute(): WearRoute = when (this) {
    is WatchNowPlayingModel.Listening -> day.toListeningRoute(rowIndex)

    is WatchNowPlayingModel.Episode -> WearRoute.EpisodePlayer(
        bookId = bookId,
        episodeNumber = episodeNumber,
        shouldResume = false,
    )
}
