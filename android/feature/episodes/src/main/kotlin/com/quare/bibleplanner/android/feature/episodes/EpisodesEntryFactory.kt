package com.quare.bibleplanner.android.feature.episodes

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination

internal class EpisodesEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = when (key) {
        is MainNavRouteDestination.Episodes -> key.toNavEntry()
        is EpisodeSeriesNavRoute -> key.toNavEntry()
        is EpisodePlayerNavRoute -> key.toNavEntry()
        else -> null
    }
}
