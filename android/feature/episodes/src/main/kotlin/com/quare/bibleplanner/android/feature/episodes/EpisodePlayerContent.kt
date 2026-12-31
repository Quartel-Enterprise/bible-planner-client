package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.statusbar.LightStatusBarIconsEffect
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.canSkip

private const val STAGE_MAX_HEIGHT_FRACTION = 0.6f
private val compactHeightMaxHeight = 480.dp
private val mediumMinWidth = 600.dp
private val expandedMinWidth = 840.dp

/*
 * Why: the watch page picks its layout from the window. A phone on its side, or the full screen button, shows only the
 * stage, unless it plays audio only, which has no video to fill the screen with. A tabletop fold splits at its hinge,
 * an unfolded book puts the hinge between the page and its tabs, and a wide window (a tablet on its side) sets them
 * side by side, or puts the video across both in theater mode; anything else, a tablet or a book held upright
 * included, reads as one column.
 */
@Composable
internal fun EpisodePlayerContent(
    state: EpisodePlayerUiState,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    var isFullScreenRequested by rememberSaveable { mutableStateOf(false) }
    var isPanelOpen by rememberSaveable { mutableStateOf(false) }
    // Why: above the full-screen switch, so the controls stay as they were when the stage moves in or out of it.
    val stageControlsShownState = rememberSaveable { mutableStateOf(false) }
    /*
     * Why: full screen left while the window is on its side stays left until it isn't, so back and the button still
     * work where the rotation request is ignored (split screen, a free-form window).
     */
    var isSideFullScreenDismissed by rememberSaveable { mutableStateOf(false) }
    var keySkip by remember { mutableStateOf<StageKeySkip?>(null) }
    val orientation = rememberPlayerOrientation()
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .episodeMinimizeBackground(MaterialTheme.colorScheme.background),
    ) {
        val loaded = state as? EpisodePlayerUiState.Loaded
        val isOnItsSide = maxWidth > maxHeight && maxHeight < compactHeightMaxHeight
        LaunchedEffect(isOnItsSide) {
            if (!isOnItsSide) isSideFullScreenDismissed = false
        }
        val isFullScreen = loaded?.isAudioOnly == false &&
            (isFullScreenRequested || (isOnItsSide && !isSideFullScreenDismissed))
        val onFullScreenToggle = {
            if (isFullScreen) {
                isFullScreenRequested = false
                isSideFullScreenDismissed = isOnItsSide
                orientation.exitFullScreen(isOnItsSide)
            } else {
                isFullScreenRequested = true
                orientation.enterFullScreen()
            }
        }
        /*
         * Why: audio only turned on from the gear, or an episode that stopped, has no video to fill the screen with, so
         * full screen is left and the phone gets its rotation back with it.
         */
        val canShowFullScreen = state !is EpisodePlayerUiState.Stopped && loaded?.isAudioOnly != true
        LaunchedEffect(canShowFullScreen) {
            if (!canShowFullScreen && isFullScreenRequested) {
                isFullScreenRequested = false
                orientation.exitFullScreen(isOnItsSide)
            }
        }
        // Why: back from a screen opened over full screen (the reader, the paywall), which gave the rotation back.
        LaunchedEffect(Unit) {
            if (isFullScreenRequested && canShowFullScreen) orientation.enterFullScreen()
        }
        // Why: however full screen is left (button, back, turning upright), the next one shows the video big again.
        LaunchedEffect(isFullScreen) {
            if (!isFullScreen) isPanelOpen = false
        }
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = isFullScreen,
            onBackCompleted = onFullScreenToggle,
        )
        // Why: composed after the full screen's, so back closes an open panel before it leaves full screen.
        NavigationBackHandler(
            state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
            isBackEnabled = isFullScreen && isPanelOpen,
            onBackCompleted = { isPanelOpen = false },
        )
        /*
         * Why: audio only has no video to widen, and a phone on its side that left full screen is too short for it, so
         * both keep the two columns. The choice stays saved, and comes back with the video or the room.
         */
        val canShowTheaterMode = loaded?.isAudioOnly != true && !isOnItsSide
        val onTheaterModeToggle = loaded?.takeIf { canShowTheaterMode }?.let { safeState ->
            { onEvent(EpisodePlayerUiEvent.OnTheaterModeToggle(!safeState.isTheaterModeEnabled)) }
        }
        val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
        val bookSplit = rememberFoldPaneSplit(windowWidthPx = constraints.maxWidth)
        val hasTheaterMode = maxWidth >= expandedMinWidth && !isFullScreen && onTheaterModeToggle != null &&
            tabletopFold == null && bookSplit == null
        val hasFullScreen = canShowFullScreen && loaded != null
        // Why: the page recomposes ten times a second, while the keys only change with the layout.
        val shortcuts = remember(loaded?.shortcuts, hasTheaterMode, hasFullScreen) {
            loaded
                ?.getSupportedShortcuts(
                    hasTheaterMode = hasTheaterMode,
                    hasFullScreen = hasFullScreen,
                ).orEmpty()
        }
        // Why: the shared player does what the key's button does; the full screen, its panel and the way out are here.
        val onShortcutPress = { shortcut: EpisodePlayerShortcut, isRepeat: Boolean ->
            val isTranscriptBehindPanel = isFullScreen && !isPanelOpen && loaded?.isTranscriptOpen == true
            when {
                isRepeat && !shortcut.isRepeatable -> Unit

                shortcut == EpisodePlayerShortcut.TRANSCRIPT && isTranscriptBehindPanel -> isPanelOpen = true

                else -> {
                    shortcut.skippedSeconds?.takeIf { loaded?.status?.canSkip == true }?.let { seconds ->
                        keySkip = StageKeySkip(
                            seconds = seconds,
                            id = (keySkip?.id ?: 0) + 1,
                        )
                    }
                    onEvent(
                        EpisodePlayerUiEvent.OnShortcutPress(
                            shortcut = shortcut,
                            isRepeat = isRepeat,
                        ),
                    )
                    when (shortcut) {
                        EpisodePlayerShortcut.FULL_SCREEN -> onFullScreenToggle()

                        EpisodePlayerShortcut.MINIMIZE -> onEvent(EpisodePlayerUiEvent.OnCloseClick)

                        EpisodePlayerShortcut.TRANSCRIPT ->
                            isPanelOpen =
                                isFullScreen && loaded?.isTranscriptOpen != true

                        else -> Unit
                    }
                }
            }
        }
        // Why: Escape does nothing by itself on Android, so it goes back here as the back gesture does in full screen.
        val onEscape = when {
            isFullScreen && isPanelOpen -> ({ isPanelOpen = false })
            isFullScreen -> onFullScreenToggle
            else -> null
        }
        val hasTheKeys = loaded?.openSheet == null && loaded?.pendingCelebrationEpisodeCount == null
        EpisodePlayerKeysBox(
            shortcuts = if (hasTheKeys) shortcuts else emptyList(),
            onPress = onShortcutPress,
            onPercentPress = { percent -> onEvent(EpisodePlayerUiEvent.OnShortcutPercentPress(percent)) },
            onEscape = onEscape,
        ) {
            CompositionLocalProvider(LocalStageKeySkip provides keySkip) {
                when {
                    loaded != null && isFullScreen -> {
                        HiddenSystemBarsEffect()
                        EpisodeWatchFullScreenLayout(
                            state = loaded,
                            isPanelOpen = isPanelOpen,
                            onPanelOpenChange = { isOpen -> isPanelOpen = isOpen },
                            onFullScreenToggle = onFullScreenToggle,
                            controlsShownState = stageControlsShownState,
                            onEvent = onEvent,
                        )
                    }

                    loaded?.isAudioOnly == true && isOnItsSide -> EpisodeWatchAudioLandscapeLayout(
                        state = loaded,
                        onEvent = onEvent,
                        modifier = Modifier.episodeMinimizeFade(),
                    )

                    tabletopFold != null -> EpisodeWatchTabletopLayout(
                        state = state,
                        fold = tabletopFold,
                        onFullScreenToggle = onFullScreenToggle,
                        controlsShownState = stageControlsShownState,
                        onEvent = onEvent,
                    )

                    bookSplit != null -> EpisodeWatchBookLayout(
                        state = state,
                        split = bookSplit,
                        onFullScreenToggle = onFullScreenToggle,
                        controlsShownState = stageControlsShownState,
                        onEvent = onEvent,
                    )

                    maxWidth >= expandedMinWidth && canShowTheaterMode && state.isTheaterModeEnabled -> {
                        LightStatusBarIconsEffect()
                        EpisodeWatchTheaterLayout(
                            state = state,
                            onFullScreenToggle = onFullScreenToggle,
                            onTheaterModeToggle = onTheaterModeToggle,
                            controlsShownState = stageControlsShownState,
                            onEvent = onEvent,
                        )
                    }

                    maxWidth >= expandedMinWidth -> EpisodeWatchExpandedLayout(
                        state = state,
                        onFullScreenToggle = onFullScreenToggle,
                        onTheaterModeToggle = onTheaterModeToggle,
                        controlsShownState = stageControlsShownState,
                        onEvent = onEvent,
                    )

                    else -> {
                        LightStatusBarIconsEffect()
                        EpisodeWatchPageLayout(
                            state = state,
                            stageModifier = Modifier
                                .widthIn(max = maxHeight * STAGE_MAX_HEIGHT_FRACTION * STAGE_ASPECT_RATIO)
                                .fillMaxWidth()
                                .aspectRatio(STAGE_ASPECT_RATIO),
                            isWide = maxWidth >= mediumMinWidth,
                            onFullScreenToggle = onFullScreenToggle,
                            controlsShownState = stageControlsShownState,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
        loaded?.let { safeState ->
            EpisodePlayerSheetsContent(
                state = safeState,
                shortcuts = shortcuts,
                isWide = maxWidth >= expandedMinWidth,
                onEvent = onEvent,
            )
        }
    }
}
