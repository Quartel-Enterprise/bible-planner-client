package com.quare.bibleplanner.wear.navigation

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.domain.model.WatchScreen
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreen
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiAction
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiAction
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiAction
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingUiAction
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingUiEvent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiAction
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiAction
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiAction
import com.quare.bibleplanner.wear.component.OpenOnPhoneResultDialog
import com.quare.bibleplanner.wear.day.WearDayScreen
import com.quare.bibleplanner.wear.day.WearDayViewModel
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteScreen
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteViewModel
import com.quare.bibleplanner.wear.home.WearHomePage
import com.quare.bibleplanner.wear.home.WearHomeScreen
import com.quare.bibleplanner.wear.listening.WearListeningScreen
import com.quare.bibleplanner.wear.listening.WearListeningViewModel
import com.quare.bibleplanner.wear.nowplaying.WearNowPlayingViewModel
import com.quare.bibleplanner.wear.reader.WearReaderScreen
import com.quare.bibleplanner.wear.reader.WearReaderViewModel
import com.quare.bibleplanner.wear.today.WearTodayScreen
import com.quare.bibleplanner.wear.today.WearTodayViewModel
import com.quare.bibleplanner.wear.version.WearBibleVersionScreen
import com.quare.bibleplanner.wear.version.WearBibleVersionViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun WearNavigationRoot(
    isPlayerRequested: Boolean,
    onPlayerRequestHandled: () -> Unit,
) {
    val backStack = rememberNavBackStack(WearRoute.Home)
    val nowPlayingPresenter = koinViewModel<WearNowPlayingViewModel>().presenter
    val nowPlaying by nowPlayingPresenter.uiState.collectAsStateWithLifecycle()
    val onNowPlayingClick = { nowPlayingPresenter.onEvent(WatchNowPlayingUiEvent.OnClick) }
    val pagerState = rememberPagerState(pageCount = { WearHomePage.entries.size })
    val trackWatchScreen = koinInject<TrackWatchScreen>()
    val visibleScreen = when (backStack.lastOrNull()) {
        is WearRoute.Day -> WatchScreen.DAY
        is WearRoute.Reader -> WatchScreen.READER
        is WearRoute.Listening -> WatchScreen.LISTENING
        is WearRoute.DayComplete -> WatchScreen.DAY_COMPLETE
        WearRoute.BibleVersion -> WatchScreen.BIBLE_VERSION
        WearRoute.EpisodeList -> WatchScreen.EPISODE_LIST
        is WearRoute.EpisodePlayer -> WatchScreen.EPISODE_PLAYER
        is WearRoute.Chapter -> WatchScreen.CHAPTER
        else -> WearHomePage.entries[pagerState.settledPage].toWatchScreen()
    }
    LaunchedEffect(visibleScreen) { trackWatchScreen(visibleScreen) }
    LaunchedEffect(nowPlayingPresenter) {
        nowPlayingPresenter.uiAction.collect { action ->
            when (action) {
                is WatchNowPlayingUiAction.OpenPlayer -> backStack.openPlayer(action.nowPlaying)
            }
        }
    }
    LaunchedEffect(isPlayerRequested) {
        if (isPlayerRequested) {
            nowPlayingPresenter.onEvent(WatchNowPlayingUiEvent.OnSystemRequest)
            onPlayerRequestHandled()
        }
    }
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
        entryProvider = entryProvider {
            entry<WearRoute.Home> {
                WearHomeScreen(pagerState) { page ->
                    when (page) {
                        WearHomePage.TODAY -> TodayRoot(
                            backStack = backStack,
                            nowPlaying = nowPlaying,
                            onNowPlayingClick = onNowPlayingClick,
                        )

                        WearHomePage.EPISODES -> EpisodesRoot(
                            backStack = backStack,
                            nowPlaying = nowPlaying,
                            onNowPlayingClick = onNowPlayingClick,
                        )
                    }
                }
            }
            entry<WearRoute.Day> { route ->
                DayRoot(
                    route = route,
                    backStack = backStack,
                )
            }
            entry<WearRoute.Reader> { route ->
                ReaderRoot(
                    route = route,
                    backStack = backStack,
                )
            }
            entry<WearRoute.Listening> { route ->
                ListeningRoot(
                    route = route,
                    backStack = backStack,
                )
            }
            entry<WearRoute.EpisodeList> { EpisodeListRoot(backStack) }
            entry<WearRoute.EpisodePlayer> { route ->
                EpisodePlayerRoot(
                    route = route,
                    backStack = backStack,
                )
            }
            entry<WearRoute.Chapter> { route -> ChapterRoot(route) }
            entry<WearRoute.BibleVersion> { BibleVersionRoot(backStack) }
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
private fun TodayRoot(
    backStack: NavBackStack<NavKey>,
    nowPlaying: WatchNowPlayingModel?,
    onNowPlayingClick: () -> Unit,
) {
    val presenter = koinViewModel<WearTodayViewModel>().presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    var openOnPhoneResult by remember { mutableStateOf<OpenOnPhoneResult?>(null) }
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                is WatchTodayUiAction.OpenDay -> backStack.open(action.day.toDayRoute())
                is WatchTodayUiAction.OpenReader -> backStack.open(action.day.toReaderRoute(rowIndex = null))
                is WatchTodayUiAction.OpenListening -> backStack.open(action.day.toListeningRoute(rowIndex = null))
                is WatchTodayUiAction.ShowDayComplete -> backStack.open(action.day.toDayCompleteRoute())
                is WatchTodayUiAction.ShowOpenOnPhoneResult -> openOnPhoneResult = action.result
            }
        }
    }
    WearTodayScreen(
        uiState = uiState,
        nowPlaying = nowPlaying,
        onEvent = presenter::onEvent,
        onNowPlayingClick = onNowPlayingClick,
    )
    OpenOnPhoneResultDialog(
        result = openOnPhoneResult,
        onDismiss = { openOnPhoneResult = null },
    )
}

@Composable
private fun DayRoot(
    route: WearRoute.Day,
    backStack: NavBackStack<NavKey>,
) {
    val presenter = koinViewModel<WearDayViewModel> { parametersOf(route.toLocation()) }.presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                is WatchDayUiAction.OpenReader -> backStack.open(action.day.toReaderRoute(action.rowIndex))
                is WatchDayUiAction.ShowDayComplete -> backStack.open(action.day.toDayCompleteRoute())
                WatchDayUiAction.OpenVersions -> backStack.open(WearRoute.BibleVersion)
                WatchDayUiAction.Close -> backStack.remove(route)
            }
        }
    }
    WearDayScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
}

// Why: the next chapter takes this one's place, so a swipe goes back to where the reading was opened from.
@Composable
private fun ReaderRoot(
    route: WearRoute.Reader,
    backStack: NavBackStack<NavKey>,
) {
    val presenter = koinViewModel<WearReaderViewModel> {
        parametersOf(route.toLocation(), route.rowIndex)
    }.presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                is WatchReaderUiAction.OpenReader -> backStack[backStack.lastIndex] =
                    action.day.toReaderRoute(action.rowIndex)

                is WatchReaderUiAction.OpenListening -> backStack.open(action.day.toListeningRoute(action.rowIndex))

                is WatchReaderUiAction.ShowDayComplete -> backStack.open(action.day.toDayCompleteRoute())

                WatchReaderUiAction.OpenVersions -> backStack.open(WearRoute.BibleVersion)

                WatchReaderUiAction.Close -> backStack.remove(route)
            }
        }
    }
    WearReaderScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
}

@Composable
private fun BibleVersionRoot(backStack: NavBackStack<NavKey>) {
    val presenter = koinViewModel<WearBibleVersionViewModel>().presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                WatchBibleVersionUiAction.Close -> backStack.remove(WearRoute.BibleVersion)
            }
        }
    }
    WearBibleVersionScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
}

// Why: the day's celebration takes the player's place when there is nothing left to play.
@Composable
private fun ListeningRoot(
    route: WearRoute.Listening,
    backStack: NavBackStack<NavKey>,
) {
    val presenter = koinViewModel<WearListeningViewModel> {
        parametersOf(route.toLocation(), route.rowIndex)
    }.presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    var openOnPhoneResult by remember { mutableStateOf<OpenOnPhoneResult?>(null) }
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                WatchListeningUiAction.Close -> backStack.remove(route)

                is WatchListeningUiAction.ShowDayComplete -> {
                    if (!action.hasMoreToPlay) backStack.remove(route)
                    backStack.open(action.day.toDayCompleteRoute())
                }

                is WatchListeningUiAction.ShowOpenOnPhoneResult -> openOnPhoneResult = action.result
            }
        }
    }
    WearListeningScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
    OpenOnPhoneResultDialog(
        result = openOnPhoneResult,
        onDismiss = { openOnPhoneResult = null },
    )
}

@Composable
private fun DayCompleteRoot(
    route: WearRoute.DayComplete,
    backStack: NavBackStack<NavKey>,
) {
    val presenter = koinViewModel<WearDayCompleteViewModel> { parametersOf(route.toLocation()) }.presenter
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

private fun WearHomePage.toWatchScreen(): WatchScreen = when (this) {
    WearHomePage.TODAY -> WatchScreen.TODAY
    WearHomePage.EPISODES -> WatchScreen.EPISODES
}
