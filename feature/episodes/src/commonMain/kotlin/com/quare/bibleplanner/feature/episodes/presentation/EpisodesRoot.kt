package com.quare.bibleplanner.feature.episodes.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.ui.utils.MainTabScaffold

/*
 * Why: no shared Compose screen can play an episode (the JVM and the web can't stream one, and iOS draws the tab in
 * SwiftUI), so the tab keeps an empty frame here; Android draws the real one in android/feature/episodes.
 */
fun EntryProviderScope<NavKey>.episodesTab(
    navigationBar: @Composable (Modifier) -> Unit,
    navigationRail: @Composable () -> Unit,
) {
    entry<MainNavRouteDestination.Episodes> {
        MainTabScaffold(
            navigationBar = navigationBar,
            navigationRail = navigationRail,
        ) {}
    }
}
