package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.episode.createEpisodePlaybackFailureMessage
import com.quare.bibleplanner.android.designsystem.layout.LocalHostedTabBarHeight
import com.quare.bibleplanner.android.designsystem.layout.LocalRevealHostedTabBar
import com.quare.bibleplanner.android.designsystem.layout.ReserveHostedTabBarHeightEffect
import com.quare.bibleplanner.android.designsystem.layout.rememberRootMiniPlayerHeight
import com.quare.bibleplanner.android.designsystem.search.VoiceSearchOverlay
import com.quare.bibleplanner.android.designsystem.search.rememberVoiceSearchController
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.LocalListDetailPane
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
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
    val appSnackbarController = koinInject<AppSnackbarController>()
    val context = LocalContext.current
    val voiceSearchEvents = remember(viewModel) { EpisodesVoiceSearchEvents(viewModel::onEvent) }
    val voiceSearch = rememberVoiceSearchController(voiceSearchEvents)
    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            EpisodesUiAction.ShowPlaybackFailure -> appSnackbarController.show(
                context.createEpisodePlaybackFailureMessage(),
            )

            is EpisodesUiAction.StartVoiceRecognition -> voiceSearch.start(action.languageTag)

            EpisodesUiAction.StopVoiceRecognition -> voiceSearch.stop()

            EpisodesUiAction.OpenMicrophoneSettings -> voiceSearch.openSettings()
        }
    }
    val openSeries = LocalListDetailPane.current?.takeIf { pane -> pane.ownerTab == MainNavRouteDestination.Episodes }
    ExpressiveTheme {
        EpisodesContent(
            state = state,
            listState = listState,
            openBookId = openSeries?.itemId?.let(BookId::valueOf),
            // Why: the list's end stays clear of the root's mini player too.
            hostedTabBarHeight = (LocalHostedTabBarHeight.current ?: 0.dp) + rememberRootMiniPlayerHeight(),
            isVoiceSearchAvailable = voiceSearch.isAvailable,
            onEvent = viewModel::onEvent,
        )
        (state as? EpisodesUiState.Loaded)?.let { loaded ->
            VoiceSearchOverlay(
                voiceSearch = loaded.voiceSearch,
                hint = stringResource(R.string.episodes_voice_hint),
                events = voiceSearchEvents,
            )
        }
    }
}
