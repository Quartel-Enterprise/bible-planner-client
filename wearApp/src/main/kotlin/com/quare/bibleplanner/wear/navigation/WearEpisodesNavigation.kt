package com.quare.bibleplanner.wear.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiAction
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiAction
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiAction
import com.quare.bibleplanner.wear.component.OpenOnPhoneResultDialog
import com.quare.bibleplanner.wear.episodes.WearEpisodeListScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodeListViewModel
import com.quare.bibleplanner.wear.episodes.WearEpisodePlayerScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodePlayerViewModel
import com.quare.bibleplanner.wear.episodes.WearEpisodesScreen
import com.quare.bibleplanner.wear.episodes.WearEpisodesViewModel
import com.quare.bibleplanner.wear.reader.WearChapterScreen
import com.quare.bibleplanner.wear.reader.WearChapterViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EpisodesRoot(
    backStack: NavBackStack<NavKey>,
    nowPlaying: WatchNowPlayingModel?,
    onNowPlayingClick: () -> Unit,
) {
    val presenter = koinViewModel<WearEpisodesViewModel>().presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                WatchEpisodesUiAction.OpenEpisodeList -> backStack.open(WearRoute.EpisodeList)

                is WatchEpisodesUiAction.OpenPlayer -> backStack.open(
                    WearRoute.EpisodePlayer(
                        bookId = action.bookId,
                        episodeNumber = action.episodeNumber,
                        shouldResume = true,
                    ),
                )
            }
        }
    }
    WearEpisodesScreen(
        uiState = uiState,
        nowPlaying = nowPlaying,
        onEvent = presenter::onEvent,
        onNowPlayingClick = onNowPlayingClick,
    )
}

@Composable
internal fun EpisodeListRoot(backStack: NavBackStack<NavKey>) {
    val presenter = koinViewModel<WearEpisodeListViewModel>().presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                is WatchEpisodeListUiAction.OpenPlayer -> backStack.open(
                    WearRoute.EpisodePlayer(
                        bookId = action.bookId,
                        episodeNumber = action.episodeNumber,
                        shouldResume = true,
                    ),
                )
            }
        }
    }
    WearEpisodeListScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
}

@Composable
internal fun EpisodePlayerRoot(
    route: WearRoute.EpisodePlayer,
    backStack: NavBackStack<NavKey>,
) {
    // Why: the player goes on to the next episodes, and the system may close the app meanwhile: it reopens on the last one.
    var episodeNumber by rememberSaveable { mutableStateOf(route.episodeNumber) }
    val presenter = koinViewModel<WearEpisodePlayerViewModel> {
        parametersOf(route.bookId, episodeNumber, route.shouldResume)
    }.presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    val playerEpisodeNumber = (uiState as? WatchEpisodePlayerUiState.Player)?.episodeNumber
    LaunchedEffect(playerEpisodeNumber) {
        playerEpisodeNumber?.let { number -> episodeNumber = number }
    }
    var openOnPhoneResult by remember { mutableStateOf<OpenOnPhoneResult?>(null) }
    LaunchedEffect(presenter) {
        presenter.uiAction.collect { action ->
            when (action) {
                WatchEpisodePlayerUiAction.Close -> backStack.remove(route)

                is WatchEpisodePlayerUiAction.OpenChapter -> backStack.open(
                    WearRoute.Chapter(
                        bookId = action.bookId,
                        chapterNumber = action.chapterNumber,
                    ),
                )

                is WatchEpisodePlayerUiAction.ShowOpenOnPhoneResult -> openOnPhoneResult = action.result
            }
        }
    }
    WearEpisodePlayerScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
    OpenOnPhoneResultDialog(
        result = openOnPhoneResult,
        onDismiss = { openOnPhoneResult = null },
    )
}

@Composable
internal fun ChapterRoot(route: WearRoute.Chapter) {
    val presenter = koinViewModel<WearChapterViewModel> {
        parametersOf(route.bookId, route.chapterNumber)
    }.presenter
    val uiState by presenter.uiState.collectAsStateWithLifecycle()
    WearChapterScreen(
        uiState = uiState,
        onEvent = presenter::onEvent,
    )
}
