package com.quare.bibleplanner.wear.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiAction
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiAction
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteScreen
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteViewModel
import com.quare.bibleplanner.wear.today.WearTodayScreen
import com.quare.bibleplanner.wear.today.WearTodayViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun WearNavigationRoot() {
    val backStack = rememberNavBackStack(WearRoute.Today)
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
        entryProvider = entryProvider {
            entry<WearRoute.Today> { TodayRoot(backStack) }
            entry<WearRoute.DayComplete> { route ->
                DayCompleteRoot(
                    route = route,
                    backStack = backStack,
                )
            }
        },
    )
}

@Composable
private fun TodayRoot(backStack: NavBackStack<NavKey>) {
    val presenter = koinViewModel<WearTodayViewModel>().presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                is WatchTodayUiAction.ShowDayComplete -> backStack.add(WearRoute.DayComplete(action.day))
            }
        }
    }
    WearTodayScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
}

@Composable
private fun DayCompleteRoot(
    route: WearRoute.DayComplete,
    backStack: NavBackStack<NavKey>,
) {
    val presenter = koinViewModel<WearDayCompleteViewModel> { parametersOf(route.toDay()) }.presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                WatchDayCompleteUiAction.Close -> backStack.remove(route)
            }
        }
    }
    WearDayCompleteScreen(uiState = uiState)
}
