package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.quare.bibleplanner.android.designsystem.layout.LocalIsInSidePanel
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.designsystem.transition.LocalSharedTransitionScope
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.navigation.getListDetailPane
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.BookEpisodesSectionViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun BookDetailsNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getListDetailPane(
        itemId = bookId,
        route = this,
        ownerTab = MainNavRouteDestination.Books,
    ),
) {
    val viewModel = koinViewModel<BookDetailsViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    // Why: keyed by the book, so two book pages in the back stack never share one series card.
    val episodesViewModel = koinViewModel<BookEpisodesSectionViewModel>(key = "book_episodes_$bookId") {
        parametersOf(this)
    }
    val episodesState by episodesViewModel.uiState.collectAsState()
    val isInSidePanel = LocalIsInSidePanel.current
    // Why: in a panel beside the list both would draw the shared elements of one transition.
    val transitionScopes = LocalSharedTransitionScope.current?.takeIf { !isInSidePanel }?.let { sharedTransitionScope ->
        val animatedVisibilityScope = LocalNavAnimatedContentScope.current
        // Why: a new instance on every state change would keep every chapter item from skipping recomposition.
        remember(sharedTransitionScope, animatedVisibilityScope) {
            TransitionScopes(
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }
    }
    ExpressiveTheme {
        BookDetailsContent(
            state = uiState,
            isInSidePanel = isInSidePanel,
            transitionScopes = transitionScopes,
            episodesState = episodesState,
            onEvent = viewModel::onEvent,
            onEpisodesEvent = episodesViewModel::onEvent,
        )
    }
}
