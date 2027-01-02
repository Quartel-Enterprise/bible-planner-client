package com.quare.bibleplanner.nativeui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.NativeAppRoot
import com.quare.bibleplanner.android.designsystem.connection.LocalConnectionActions
import com.quare.bibleplanner.android.designsystem.cover.CoverCompositionStore
import com.quare.bibleplanner.android.designsystem.cover.LocalCoverCompositionStore
import com.quare.bibleplanner.android.designsystem.layout.LocalMainBottomBarState
import com.quare.bibleplanner.android.designsystem.layout.LocalMainFabVisibilityState
import com.quare.bibleplanner.android.designsystem.layout.LocalRootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.MainBottomBarState
import com.quare.bibleplanner.android.designsystem.layout.MainFabVisibilityState
import com.quare.bibleplanner.android.designsystem.layout.RootMiniPlayerState
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.android.designsystem.layout.rememberIsInPictureInPicture
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.feature.bibleversion.PendingBibleUpdatesPromptEffect
import com.quare.bibleplanner.android.feature.daystudy.background.DayStudyBackgroundCardOverlay
import com.quare.bibleplanner.android.feature.episodes.EpisodeMiniPlayerOverlay
import com.quare.bibleplanner.android.feature.inappupdate.InAppUpdateDownloadOverlay
import com.quare.bibleplanner.android.feature.read.ListeningMiniPlayerOverlay
import com.quare.bibleplanner.android.navigation.RequiredNativeEntryProvider
import com.quare.bibleplanner.android.navigation.root.AndroidRootNavDisplay
import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyPanelViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/*
 * Why: Android's root: it follows the app's theme, language and foreground through AppViewModel, and draws the
 * native entries through AndroidRootNavDisplay in android/designsystem's AppTheme. Each native entry applies
 * ExpressiveTheme itself.
 */
internal class AndroidAppRoot(
    private val nativeEntries: RequiredNativeEntryProvider,
) : NativeAppRoot {
    private val defaultPaneWidth = 400.dp

    @Composable
    override fun Content(
        getSpecificColors: @Composable (isAppInDarkTheme: Boolean) -> ColorScheme?,
        onThemeResolved: (isAppInDarkTheme: Boolean) -> Unit,
    ) {
        val appViewModel = koinViewModel<AppViewModel>()
        val theme by appViewModel.themeState.collectAsState()
        val contrast by appViewModel.contrastState.collectAsState()
        LifecycleEventEffect(
            event = Lifecycle.Event.ON_START,
            onEvent = appViewModel::onAppForegrounded,
        )
        LifecycleEventEffect(
            event = Lifecycle.Event.ON_STOP,
            onEvent = appViewModel::onAppBackgrounded,
        )
        ApplyAppLocaleEffect()
        PendingBibleUpdatesPromptEffect()
        val mainBottomBarState = remember { MainBottomBarState() }
        val mainFabVisibilityState = remember { MainFabVisibilityState() }
        val rootMiniPlayerState = remember { RootMiniPlayerState() }
        CompositionLocalProvider(
            LocalMainBottomBarState provides mainBottomBarState,
            LocalMainFabVisibilityState provides mainFabVisibilityState,
            LocalRootMiniPlayerState provides rootMiniPlayerState,
            LocalCoverCompositionStore provides koinInject<CoverCompositionStore>(),
            LocalConnectionActions provides rememberConnectionActions(),
        ) {
            AppTheme(
                theme = theme,
                contrastType = contrast,
                getSpecificColors = getSpecificColors,
                onThemeResolved = onThemeResolved,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    RootNavDisplay()
                }
            }
        }
    }

    @Composable
    private fun RootNavDisplay() {
        val dayStudyPanelViewModel = koinViewModel<DayStudyPanelViewModel>()
        val savedReadingFraction by dayStudyPanelViewModel.savedReadingFraction.collectAsState()
        val isStudyPaneOpen by dayStudyPanelViewModel.isStudyPaneOpen.collectAsState()
        val isInPictureInPicture = rememberIsInPictureInPicture()
        AndroidRootNavDisplay(
            entryFor = nativeEntries::entryFor,
            isStudyPaneOpen = isStudyPaneOpen,
            getReadingFraction = { windowWidth ->
                DayStudyPanelRatio.getReadingFraction(
                    savedFraction = savedReadingFraction,
                    windowWidth = windowWidth,
                    defaultPaneWidth = defaultPaneWidth.value,
                )
            },
            getReadingFractionRange = DayStudyPanelRatio::getRange,
            onReadingFractionCommit = dayStudyPanelViewModel::onReadingFractionChanged,
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            // Why: hidden rather than removed in the Picture-in-Picture window, so they keep their state for after it.
            overlaysBelowSnackbar = { isWide, bottomInsetPx ->
                Box(modifier = Modifier.matchParentSize().hiddenWhen(isInPictureInPicture)) {
                    ListeningMiniPlayerOverlay()
                    EpisodeMiniPlayerOverlay()
                    DayStudyBackgroundCardOverlay(
                        isWide = isWide,
                        bottomInsetPx = bottomInsetPx,
                    )
                    SyncStatusOverlay(bottomInsetPx = bottomInsetPx)
                    ConnectionNoticeOverlay(bottomInsetPx = bottomInsetPx)
                }
            },
            overlaysAboveSnackbar = { _, bottomInsetPx ->
                InAppUpdateDownloadOverlay(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .bottomPadding(heightPx = bottomInsetPx)
                        .hiddenWhen(isInPictureInPicture),
                )
            },
        )
    }
}

private fun Modifier.hiddenWhen(isHidden: Boolean): Modifier = graphicsLayer { alpha = if (isHidden) 0f else 1f }
