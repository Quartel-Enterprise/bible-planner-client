package com.quare.bibleplanner.core.watchlink.domain.usecase

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkConnectionResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel

fun interface AwaitWatchLinkConnection {
    suspend operator fun invoke(link: WatchLinkModel): WatchLinkConnectionResult
}
