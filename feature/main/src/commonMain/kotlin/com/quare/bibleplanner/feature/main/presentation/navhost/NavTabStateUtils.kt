package com.quare.bibleplanner.feature.main.presentation.navhost

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.navigationSavedStateConfiguration

// Why: built from the tabs the platform lists, so a saved tab it doesn't list restores the start tab instead.
@Composable
public fun rememberNavTabState(tabs: List<MainNavRouteDestination>): NavTabState {
    val backStacks: Map<MainNavRouteDestination, NavBackStack<NavKey>> = tabs.associateWith { tab ->
        rememberNavBackStack(navigationSavedStateConfiguration, tab)
    }
    val selectedKeyState = rememberSaveable { mutableStateOf(tabs.first().toSavedKey()) }
    return remember {
        NavTabState(
            tabs = tabs,
            backStacks = backStacks,
            selectedKeyState = selectedKeyState,
        )
    }
}
