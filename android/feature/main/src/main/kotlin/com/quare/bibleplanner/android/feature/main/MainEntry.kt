package com.quare.bibleplanner.android.feature.main

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationForwardHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.navigation.LocalListDetailPane
import com.quare.bibleplanner.android.navigation.LocalMainEntryAnimatedContentScope
import com.quare.bibleplanner.android.navigation.LocalProfilePanelRoute
import com.quare.bibleplanner.android.navigation.getMainListPane
import com.quare.bibleplanner.android.navigation.transition.rememberNavigationTransitions
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.navigation.RequiredNativeEntryProvider
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiAction
import com.quare.bibleplanner.feature.main.presentation.navhost.NavTabState
import com.quare.bibleplanner.feature.main.presentation.navhost.rememberNavTabState
import com.quare.bibleplanner.feature.main.presentation.viewmodel.MainScreenViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

internal fun MainNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    // Why: the main screen is the list that a book, a series or a preference of the Profile tab opens in a panel beside.
    metadata = getMainListPane(),
) {
    MainEntryContent(animatedContentScope = LocalNavAnimatedContentScope.current)
}

@Composable
private fun MainEntryContent(animatedContentScope: AnimatedContentScope) {
    val viewModel = koinViewModel<MainScreenViewModel>()
    val tabState = rememberNavTabState()
    val trackDestination = koinInject<TrackDestination>()
    val selectedTab = tabState.selectedTab
    LaunchedEffect(selectedTab) {
        trackDestination(selectedTab)
    }
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is MainScreenUiAction.NavigateToBottomRoute ->
                (uiAction.route as? MainNavRouteDestination)?.let(tabState::switchTo)
        }
    }
    NavigationForwardHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isForwardEnabled = tabState.canGoForward,
        onForwardCompleted = tabState::goForward,
    )
    val navigator = koinInject<Navigator>()
    val openListDetail = LocalListDetailPane.current
    /*
     * Why: a book or a series open in the panel beside the list belongs to its tab, and the rail stays in reach beside
     * it, so leaving the tab closes it instead of carrying it along to another tab.
     */
    LaunchedEffect(
        selectedTab,
        openListDetail,
    ) {
        if (openListDetail != null && selectedTab != openListDetail.ownerTab) {
            navigator.navigateBackFrom(openListDetail.route)
        }
    }
    val openProfileRoute = LocalProfilePanelRoute.current
    /*
     * Why: the same for a preference open in the panel beside the Profile tab. Back is the panel's own: the screen
     * in it closes itself, so it tracks its dismissal as it does as a sheet.
     */
    LaunchedEffect(
        selectedTab,
        openProfileRoute,
    ) {
        if (openProfileRoute != null && selectedTab != MainNavRouteDestination.Profile) {
            navigator.navigateBackFrom(openProfileRoute)
        }
    }
    val tabItems by viewModel.mainNavigationItemModels.collectAsState()
    val settledTabRoutes by viewModel.settledTabRoutes.collectAsState()
    LaunchedEffect(settledTabRoutes) {
        settledTabRoutes?.let(tabState::keepSelectedIn)
    }
    MainContent(
        tabItems = tabItems,
        selectedTab = selectedTab,
        onEvent = viewModel::onEvent,
    ) {
        MainTabsNavDisplay(
            tabState = tabState,
            animatedContentScope = animatedContentScope,
        )
        // Why: declared after the tabs' own back handling, so back closes the item before it walks the tab history.
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = openListDetail != null,
            onBackCompleted = {
                openListDetail?.let { pane -> navigator.navigateBackFrom(pane.route) }
            },
        )
    }
}

@Composable
private fun MainTabsNavDisplay(
    tabState: NavTabState,
    animatedContentScope: AnimatedContentScope,
) {
    // Why: the app's provider covers the tab keys too, so a tab without a native screen fails instead of falling back.
    val nativeEntries = koinInject<RequiredNativeEntryProvider>()
    val navigationTransitions = rememberNavigationTransitions()
    // Why: native tabs only get their key, so they read the root entry's scope here for their shared elements.
    CompositionLocalProvider(LocalMainEntryAnimatedContentScope provides animatedContentScope) {
        NavDisplay(
            entries = tabState.toDecoratedEntries(nativeEntries::entryFor),
            modifier = Modifier.fillMaxSize(),
            onBack = tabState::goBack,
            transitionSpec = { navigationTransitions.createTabSwitchTransition() },
            popTransitionSpec = { navigationTransitions.createTabSwitchTransition() },
            predictivePopTransitionSpec = { navigationTransitions.createTabSwitchTransition() },
        )
    }
}
