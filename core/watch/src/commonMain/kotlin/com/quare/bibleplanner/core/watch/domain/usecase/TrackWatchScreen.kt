package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchScreen

fun interface TrackWatchScreen {
    operator fun invoke(screen: WatchScreen)
}
