package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.layout.LocalHostedTabBarHeight
import com.quare.bibleplanner.android.designsystem.layout.LocalRevealHostedTabBar
import com.quare.bibleplanner.android.designsystem.layout.ReserveHostedTabBarHeightEffect
import com.quare.bibleplanner.android.designsystem.layout.rememberRootMiniPlayerHeight
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.LocalListDetailPane
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodesViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

internal fun MainNavRouteDestination.Episodes.toNavEntry(): NavEntry<NavKey> = NavEntry(key = this) {
    EpisodesTabEntryContent()
}

@Composable
private fun EpisodesTabEntryContent() {
    val viewModel = koinViewModel<EpisodesViewModel>()
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val revealHostedTabBar = LocalRevealHostedTabBar.current
    val searchQuery = (state as? EpisodesUiState.Loaded)?.searchQuery
    // Why: the last query seen survives leaving the tab, so coming back keeps the scroll instead of jumping to the top.
    var handledQuery by rememberSaveable { mutableStateOf<String?>(null) }
    // Why: a new search shows its results from the top, with the bar back in view.
    LaunchedEffect(searchQuery) {
        if (searchQuery == null || searchQuery == handledQuery) return@LaunchedEffect
        val isFirstQuery = handledQuery == null
        handledQuery = searchQuery
        if (isFirstQuery) return@LaunchedEffect
        revealHostedTabBar()
        listState.scrollToItem(0)
    }
    ReserveHostedTabBarHeightEffect()
    val openSeries = LocalListDetailPane.current?.takeIf { pane -> pane.ownerTab == MainNavRouteDestination.Episodes }
    val navigator = koinInject<Navigator>()
    ExpressiveTheme {
        EpisodesContent(
            state = state,
            listState = listState,
            openBookId = openSeries?.itemId,
            // Why: the list's end stays clear of the root's mini player too.
            hostedTabBarHeight = (LocalHostedTabBarHeight.current ?: 0.dp) + rememberRootMiniPlayerHeight(),
            onEvent = { event ->
                val clickedBookId = (event as? EpisodesUiEvent.OnBookClick)?.bookId?.name
                /*
                 * Why: the open series leaves the back stack before the next one enters, through the same ordered
                 * commands, so back closes the panel instead of walking through the series opened before.
                 */
                if (openSeries != null && clickedBookId != null && clickedBookId != openSeries.itemId) {
                    navigator.navigateBackFrom(openSeries.route)
                }
                viewModel.onEvent(event)
            },
        )
    }
}
