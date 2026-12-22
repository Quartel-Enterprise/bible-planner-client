package com.quare.bibleplanner.android.navigation.root

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isForwardPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationForwardHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldOrientation
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberWindowFoldReading
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout
import com.quare.bibleplanner.android.designsystem.layout.LocalWideDialog
import com.quare.bibleplanner.android.designsystem.layout.aboveRootMiniPlayer
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.android.designsystem.layout.mainContentBottomInsetPx
import com.quare.bibleplanner.android.designsystem.pointer.HeldPointerState
import com.quare.bibleplanner.android.designsystem.pointer.LocalHeldPointer
import com.quare.bibleplanner.android.designsystem.pointer.heldPointerHost
import com.quare.bibleplanner.android.designsystem.readerpane.LocalIsStudyPaneShown
import com.quare.bibleplanner.android.designsystem.readerpane.LocalReaderSidePane
import com.quare.bibleplanner.android.designsystem.readerpane.LocalStudyPaneSupport
import com.quare.bibleplanner.android.designsystem.readerpane.ReaderSidePaneState
import com.quare.bibleplanner.android.designsystem.transition.LocalSharedTransitionScope
import com.quare.bibleplanner.android.navigation.MainListPaneKey
import com.quare.bibleplanner.android.navigation.root.scene.SheetWindowShape
import com.quare.bibleplanner.android.navigation.root.scene.StudyPanelFoldSplit
import com.quare.bibleplanner.android.navigation.root.scene.StudyPanelScene
import com.quare.bibleplanner.android.navigation.root.strategy.ListDetailPanelSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.ProfilePanelSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.SheetSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.StudyPanelSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.VerseSelectionSceneStrategy
import com.quare.bibleplanner.android.navigation.root.strategy.WideDialogSceneStrategy
import com.quare.bibleplanner.android.navigation.transition.rememberNavigationTransitions
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.SheetPaneKey
import com.quare.bibleplanner.core.model.route.navigationSavedStateConfiguration
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.resolveText
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import org.koin.compose.koinInject

// Why: from this width the day is a dialog over the plan and the sheets lay their controls out side by side.
private val wideLayoutMinWidth = 700.dp
private val dayDialogMinHeight = 480.dp
private val bookPanelMinWidth = 840.dp
private val bookPanelMinHeight = 480.dp
private val bookListPaneDefaultWidth = 480.dp
private val bookPaneMinWidth = 280.dp
private val instantTransition: ContentTransform = EnterTransition.None togetherWith ExitTransition.None

/*
 * Why: the native Android host of the shared back stack: it follows the Navigator's commands, tracks each
 * destination, keeps the stack across activity recreation, lays the entries out as sheets, dialogs and the wide study
 * and verse selection panes, and shows the app's snackbar. The screens come from entryFor, the native entries, and
 * what sits over them (the study and update cards) from the two overlay slots, drawn below and above the snackbar.
 */
@Composable
fun AndroidRootNavDisplay(
    entryFor: (NavKey) -> NavEntry<NavKey>,
    isStudyPaneOpen: Boolean?,
    getReadingFraction: (windowWidth: Float) -> Float,
    getReadingFractionRange: (windowWidth: Float) -> ClosedFloatingPointRange<Float>,
    onReadingFractionCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    overlaysBelowSnackbar: @Composable BoxScope.(isWide: Boolean, bottomInsetPx: () -> Float) -> Unit = { _, _ -> },
    overlaysAboveSnackbar: @Composable BoxScope.(isWide: Boolean, bottomInsetPx: () -> Float) -> Unit = { _, _ -> },
) {
    val appBackStack = koinInject<AppBackStack>()
    val savedBackStack = rememberNavBackStack(navigationSavedStateConfiguration, MainNavRoute)
    SavedBackStackEffect(
        appBackStack = appBackStack,
        savedBackStack = savedBackStack,
    )
    val backStack by appBackStack.entries.collectAsState()
    val canNavigateForward by appBackStack.canNavigateForward.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    // Why: the remembered study panel strategy keeps calling the latest commit, not the first one it was built with.
    val currentGetReadingFraction by rememberUpdatedState(getReadingFraction)
    val currentOnReadingFractionCommit by rememberUpdatedState(onReadingFractionCommit)
    TrackDestinationEffect(backStack.lastOrNull())
    AppSnackbarEffect(snackbarHostState)
    NavigationForwardHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isForwardEnabled = canNavigateForward,
        onForwardCompleted = appBackStack::navigateForward,
    )
    val foldReading = rememberWindowFoldReading()
    val fold = foldReading.fold
    /*
     * Why: a recreated activity (a theme or font change) draws its first frames before the fold is read. Saved, the
     * last posture keeps those frames from calling a tabletop window wide and opening a study panel beside a screen,
     * or from calling a window under 700dp half opened like a book narrow and closing the study beside a screen.
     */
    var wasTabletop by rememberSaveable { mutableStateOf(false) }
    var wasBookHalfOpened by rememberSaveable { mutableStateOf(false) }
    // Why: null until the remembered choice is read, and a recreated process keeps the pane it was showing until then.
    var wasStudyPaneOpen by rememberSaveable { mutableStateOf(false) }
    val isPaneOpen = isStudyPaneOpen ?: wasStudyPaneOpen
    val isTabletop = if (foldReading.isKnown) fold?.isTabletop == true else wasTabletop
    val heldPointer = remember { HeldPointerState() }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .mouseBackForwardNavigation()
            .heldPointerHost(heldPointer),
    ) {
        /*
         * Why: a book opens beside the list from the expanded width class on a window tall enough for both, which
         * leaves a phone on its side out. A window lying off-center across a hinge keeps the default split unless
         * both sides fit a pane.
         */
        val minPaneWidthPx = with(LocalDensity.current) { bookPaneMinWidth.roundToPx() }
        val bookFold = fold?.takeIf {
            it.orientation == WindowFoldOrientation.VERTICAL &&
                maxWidth >= foldLayoutMinWidth &&
                it.bounds.left >= minPaneWidthPx &&
                constraints.maxWidth - it.bounds.right >= minPaneWidthPx
        }
        /*
         * Why: standing like a laptop, a screen splits at the hinge into what is read and what is touched instead of
         * getting a study panel beside it. Half opened like a book, the two sides of the hinge are two panes even on
         * a window under the usual width.
         */
        val isBookHalfOpened = if (foldReading.isKnown) bookFold?.isHalfOpened == true else wasBookHalfOpened
        SideEffect {
            if (foldReading.isKnown) {
                wasTabletop = isTabletop
                wasBookHalfOpened = isBookHalfOpened
            }
            wasStudyPaneOpen = isPaneOpen
        }
        val isWide = !isTabletop && (maxWidth > wideLayoutMinWidth || isBookHalfOpened)
        val studyPaneSupport = if (isTabletop) {
            StudyPaneSupport.UNAVAILABLE
        } else {
            StudyPaneSupport.getForWindow(
                width = maxWidth.value,
                height = maxHeight.value,
                isSplitByVerticalHinge = isBookHalfOpened,
                hasMarginPage = true,
            )
        }
        val isStudyPaneShown = studyPaneSupport.isPaneShown(isPaneOpen)
        /*
         * Why: the selected verses' panel sits beside the text where a pane could, open or closed. A short wide window
         * (a phone on its side) has it there too, since over the bottom it would cover the text it is about.
         */
        val isSelectionBeside = isWide &&
            (studyPaneSupport != StudyPaneSupport.UNAVAILABLE || maxHeight < dayDialogMinHeight)
        // Why: wide alone would make a dialog of the day on a phone on its side, which has no height for one.
        val fitsWideDialog = isWide && maxHeight >= dayDialogMinHeight
        // Why: read through a state, so a rotation changes an open sheet's form without replacing its scene.
        val sheetWindowShape by rememberUpdatedState(
            when {
                maxWidth <= maxHeight -> SheetWindowShape.PORTRAIT
                isTabletop -> SheetWindowShape.TABLETOP
                maxHeight < dayDialogMinHeight -> SheetWindowShape.SHORT_LANDSCAPE
                else -> SheetWindowShape.LANDSCAPE
            },
        )
        // Why: standing like a laptop, a book takes the whole window and splits it at the hinge instead.
        val isSidePanelEnabled = !isTabletop &&
            ((maxWidth >= bookPanelMinWidth && maxHeight >= bookPanelMinHeight) || bookFold?.isHalfOpened == true)
        /*
         * Why: on a foldable opened like a book the hinge is the line between the list and the book. The fold's bounds
         * are in the window's left-to-right pixels, while the list is laid out from the start edge.
         */
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val bookListPaneWidth = bookFold?.let { verticalFold ->
            val listPaneWidthPx = if (layoutDirection == LayoutDirection.Ltr) {
                verticalFold.bounds.left
            } else {
                constraints.maxWidth - verticalFold.bounds.right
            }
            with(density) { listPaneWidthPx.coerceAtLeast(0).toDp() }
        } ?: bookListPaneDefaultWidth
        val bookPaneGap = bookFold?.let { with(density) { it.bounds.width.toDp() } } ?: 0.dp
        // Why: a study beside the reader meets it at the same hinge as a book meets the list.
        val studyPanelFoldSplit = bookFold?.let {
            StudyPanelFoldSplit(
                mainPaneWidth = bookListPaneWidth,
                gap = bookPaneGap,
            )
        }
        val displayBackStack = rememberDisplayBackStack(
            isStudyPaneShown = isStudyPaneShown,
            backStack = backStack,
            appBackStack = appBackStack,
        )
        // Why: after rememberDisplayBackStack, so the stack knows whether the pane shows before a command runs.
        NavigationCommandCollector(appBackStack)
        val displayedEntryCount = displayBackStack.size
        /*
         * Why: NavDisplay calls back once per entry the scene leaves, and navigateBack already pops the study with
         * the entry beside it, so the later calls must pop nothing. The size is read from the StateFlow because the
         * collected state only catches up after these synchronous calls.
         */
        val onNavigateBack: () -> Unit = {
            if (appBackStack.entries.value.size >= displayedEntryCount) {
                appBackStack.navigateBack()
            }
        }
        val navigationTransitions = rememberNavigationTransitions()
        val bottomInsetPx = mainContentBottomInsetPx()
        val readerSidePane = remember { ReaderSidePaneState() }
        CompositionLocalProvider(
            LocalIsWideLayout provides isWide,
            LocalWindowFold provides fold,
            LocalReaderSidePane provides readerSidePane,
            LocalHeldPointer provides heldPointer,
            LocalStudyPaneSupport provides studyPaneSupport,
            LocalIsStudyPaneShown provides isStudyPaneShown,
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavDisplay(
                        backStack = displayBackStack,
                        onBack = onNavigateBack,
                        sceneStrategies = listOf(
                            remember(
                                isSidePanelEnabled,
                                bookListPaneWidth,
                                bookPaneGap,
                            ) {
                                ProfilePanelSceneStrategy(
                                    isEnabled = isSidePanelEnabled,
                                    listPaneWidth = bookListPaneWidth,
                                    paneGap = bookPaneGap,
                                )
                            },
                            SheetSceneStrategy(windowShape = { sheetWindowShape }),
                            DialogSceneStrategy(),
                            remember(fitsWideDialog) { WideDialogSceneStrategy(isEnabled = fitsWideDialog) },
                            remember(isStudyPaneShown, studyPanelFoldSplit) {
                                StudyPanelSceneStrategy(
                                    isStudyPaneShown = isStudyPaneShown,
                                    getReadingFraction = { windowWidth -> currentGetReadingFraction(windowWidth) },
                                    getReadingFractionRange = getReadingFractionRange,
                                    foldSplit = studyPanelFoldSplit,
                                    onReadingFractionCommit = { fraction -> currentOnReadingFractionCommit(fraction) },
                                )
                            },
                            remember(
                                isSelectionBeside,
                                isBookHalfOpened,
                                studyPanelFoldSplit,
                            ) {
                                VerseSelectionSceneStrategy(
                                    isBeside = isSelectionBeside,
                                    foldSplit = studyPanelFoldSplit?.takeIf { isBookHalfOpened },
                                )
                            },
                            remember(
                                isSidePanelEnabled,
                                bookListPaneWidth,
                                bookPaneGap,
                            ) {
                                ListDetailPanelSceneStrategy(
                                    isEnabled = isSidePanelEnabled,
                                    listPaneWidth = bookListPaneWidth,
                                    paneGap = bookPaneGap,
                                )
                            },
                        ),
                        sharedTransitionScope = this@SharedTransitionLayout,
                        transitionSpec = {
                            if (isTogglingStudyPane()) {
                                instantTransition
                            } else {
                                navigationTransitions.createForwardTransition()
                            }
                        },
                        popTransitionSpec = {
                            if (isTogglingStudyPane()) {
                                instantTransition
                            } else {
                                navigationTransitions.createBackwardTransition()
                            }
                        },
                        predictivePopTransitionSpec = { swipeEdge ->
                            navigationTransitions.createPredictiveBackTransition(swipeEdge = swipeEdge)
                        },
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                            rememberRootMiniPlayerNavEntryDecorator(),
                        ),
                        entryProvider = entryFor,
                    )
                }
            }
            overlaysBelowSnackbar(this@BoxWithConstraints, isWide, bottomInsetPx)
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .bottomPadding(heightPx = bottomInsetPx),
            )
            overlaysAboveSnackbar(this@BoxWithConstraints, isWide, bottomInsetPx)
        }
    }
}

/*
 * Why: the pane comes and goes beside a reader that stays, but the study is an entry of the stack, so NavDisplay would
 * slide the reader away and back as if another page had opened.
 */
private fun AnimatedContentTransitionScope<Scene<NavKey>>.isTogglingStudyPane(): Boolean =
    initialState.key == targetState.key && (initialState is StudyPanelScene || targetState is StudyPanelScene)

@Composable
private fun TrackDestinationEffect(currentNavKey: NavKey?) {
    val trackDestination = koinInject<TrackDestination>()
    LaunchedEffect(currentNavKey) {
        currentNavKey?.let(trackDestination::invoke)
    }
}

/*
 * Why: collect, not ActionCollector's collectLatest, so a new message waits for the one showing instead of cancelling
 * it, as AppSnackbarController's queue promises.
 */
@Composable
private fun AppSnackbarEffect(snackbarHostState: SnackbarHostState) {
    val appSnackbarController = koinInject<AppSnackbarController>()
    LaunchedEffect(appSnackbarController, snackbarHostState) {
        appSnackbarController.messages.collect { message ->
            snackbarHostState.showSnackbar(
                message = message.resolveText(),
                withDismissAction = message.isDismissible,
            )
        }
    }
}

@Composable
private fun NavigationCommandCollector(appBackStack: AppBackStack) {
    val navigator = koinInject<Navigator>()
    LaunchedEffect(appBackStack, navigator) {
        appBackStack.follow(navigator.commands)
    }
}

/*
 * Why: the shared back stack is a process-wide single, so each new composition starts from its own saved routes: a
 * recreated activity gets its screens back, and a fresh one (even in a process that is still alive, such as one kept
 * by the audio service) starts from MainNavRoute.
 */
@Composable
private fun SavedBackStackEffect(
    appBackStack: AppBackStack,
    savedBackStack: MutableList<NavKey>,
) {
    // Why: restored during composition so the first frame already draws the saved screen.
    remember(appBackStack, savedBackStack) {
        appBackStack.restore(savedBackStack.toList())
    }
    LaunchedEffect(appBackStack, savedBackStack) {
        appBackStack.entries.collect { routes ->
            if (savedBackStack.toList() != routes) {
                savedBackStack.clear()
                savedBackStack.addAll(routes)
            }
        }
    }
}

// Why: a mouse's back and forward buttons move through the stack, as on a desktop or a Chromebook.
@Composable
private fun Modifier.mouseBackForwardNavigation(): Modifier {
    val dispatcherOwner = LocalNavigationEventDispatcherOwner.current
    val navigationInput = remember { DirectNavigationEventInput() }
    DisposableEffect(dispatcherOwner, navigationInput) {
        val dispatcher = dispatcherOwner?.navigationEventDispatcher
        dispatcher?.addInput(navigationInput)
        onDispose { dispatcher?.removeInput(navigationInput) }
    }
    return pointerInput(dispatcherOwner) {
        if (dispatcherOwner == null) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press) {
                    if (event.buttons.isBackPressed) {
                        navigationInput.backCompleted()
                    } else if (event.buttons.isForwardPressed) {
                        navigationInput.forwardCompleted()
                    }
                }
            }
        }
    }
}

/*
 * Why: every screen but the main one, which floats the mini player over its tab bar, and the sheets and dialogs, which
 * sit over it in their own window, is laid out above the root's mini player; per entry, so each side of a transition or
 * a panel beside the main screen keeps its own room.
 */
@Composable
private fun rememberRootMiniPlayerNavEntryDecorator(): NavEntryDecorator<NavKey> = remember {
    val dialogKeys = DialogSceneStrategy.dialog().keys
    NavEntryDecorator { entry ->
        val metadata = entry.metadata
        // Why: a wide dialog (the day, the Bible versions) sits over the mini player, in the dialog's own window.
        val isWideDialog = LocalWideDialog.current != null
        val isAboveMiniPlayer = metadata[MainListPaneKey] != true &&
            metadata[SheetPaneKey] != true &&
            !metadata.keys.containsAll(dialogKeys)
        if (isAboveMiniPlayer) {
            // Why: the box stays either way, so resizing across the width keeps the screen's composition.
            Box(modifier = if (isWideDialog) Modifier else Modifier.aboveRootMiniPlayer()) {
                entry.Content()
            }
        } else {
            entry.Content()
        }
    }
}
