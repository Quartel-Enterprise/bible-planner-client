package com.quare.bibleplanner.nativeui.root

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport
import com.quare.bibleplanner.core.model.navigation.toRootLayout
import com.quare.bibleplanner.core.model.navigation.toStackWithoutHiddenStudies
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ShouldShowBibleUpdatePromptUseCase
import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyPanelViewModel
import com.quare.bibleplanner.nativeui.NativeScreenFactory
import com.quare.bibleplanner.navigation.hostBackStack
import com.quare.bibleplanner.navigation.promptPendingBibleUpdates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/*
 * Why: the SwiftUI root's host of the shared back stack, the iOS analogue of AndroidRootNavDisplay and of the
 * web's NavigationPresenter: it has AppBackStack follow the Navigator's commands, tracks each destination, reports the
 * root's width so the day shows as a dialog and the chapter study opens beside the reader, and lays the entries out as
 * the scene strategies do. It also opens the pending Bible updates prompt when there are new revisions to offer, as
 * Android's PendingBibleUpdatesPromptEffect does. Only one host per process follows the commands, so Swift keeps
 * exactly one of these; dispose() stops it.
 */
class NativeRootNavigation(
    // Why: in points, the pane's width until the person drags the divider; an iPad's is wider than a Mac's.
    private val defaultStudyPaneWidth: Float,
    screenFactory: NativeScreenFactory,
) {
    private val koin = KoinPlatform.getKoin()
    private val backStack = koin.get<AppBackStack>()
    private val navigator = koin.get<Navigator>()
    private val trackDestination = koin.get<TrackDestination>()
    private val screens = NativeRootScreens(screenFactory)
    private val scope = MainScope()
    private val panelHolder = ViewModelHolder(DayStudyPanelViewModel::class) { koin.get() }
    private val size = MutableStateFlow(
        NativeRootSize(
            isWide = false,
            fitsWideDialog = false,
            isSelectionBeside = false,
            studyPaneSupport = StudyPaneSupport.UNAVAILABLE,
            isStudyPaneShown = false,
        ),
    )
    private var entries: List<NativeRootEntry> = emptyList()

    val stateWatcher: FlowWatcher<NativeRootState> = FlowWatcher(
        flow = combine(
            flow = backStack.entries,
            flow2 = size,
            transform = ::toState,
        ),
        scope = scope,
    )

    // Why: the share of the width the person gave the reader beside its study; nothing until they drag the divider.
    val savedReadingFractionWatcher: FlowWatcher<Float> = FlowWatcher(
        flow = panelHolder.viewModel.savedReadingFraction.filterNotNull(),
        scope = scope,
    )

    init {
        scope.hostBackStack(
            backStack = backStack,
            navigator = navigator,
            trackDestination = trackDestination,
            // Why: as AndroidRootNavDisplay does on each new top, so a reader opened wide gets its study.
            onNewTop = {
                backStack.updateLayout(
                    isStudyPaneShown = size.value.isStudyPaneShown,
                    isClosingStudyPane = false,
                )
            },
        )
        scope.promptPendingBibleUpdates(
            shouldShowBibleUpdatePrompt = koin.get<ShouldShowBibleUpdatePromptUseCase>(),
            navigator = navigator,
        )
        // Why: immediate, so the pane is there before the commands of a reader that learned of it at the same time.
        scope.launch(Dispatchers.Main.immediate) {
            panelHolder.viewModel.isStudyPaneOpen
                .filterNotNull()
                .collect { isOpen ->
                    updateLayout(
                        size.value.copy(isStudyPaneShown = size.value.studyPaneSupport.isPaneShown(isOpen)),
                    )
                }
        }
    }

    /*
     * Why: wide is wider than 700 points. Whether the study may sit beside the reader is StudyPaneSupport's rule, asked
     * with the room the pages have (a Mac's sidebar left out); a window too small for the pane drops the study in it. A
     * window that is wide and tall enough also draws the day as a dialog.
     */
    fun onLayoutChange(
        width: Float,
        height: Float,
        isWide: Boolean,
        fitsWideDialog: Boolean,
        isSplitByVerticalHinge: Boolean,
    ) {
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = isSplitByVerticalHinge,
            hasMarginPage = true,
        )
        updateLayout(
            NativeRootSize(
                isWide = isWide,
                fitsWideDialog = fitsWideDialog,
                isSelectionBeside = support.isSelectionBeside(
                    isWide = isWide,
                    height = height,
                ),
                studyPaneSupport = support,
                isStudyPaneShown = support.isPaneShown(
                    isPaneOpen = panelHolder.viewModel.isStudyPaneOpen.value == true,
                ),
            ),
        )
    }

    // Why: also what keeps a drag in range, handed the fraction the divider was dragged to.
    fun getReadingFraction(
        savedFraction: Float?,
        windowWidth: Float,
    ): Float = DayStudyPanelRatio.getReadingFraction(
        savedFraction = savedFraction,
        windowWidth = windowWidth,
        defaultPaneWidth = defaultStudyPaneWidth,
    )

    // Why: the pane is there before the study that goes in it, and until after the study left it.
    private fun updateLayout(newSize: NativeRootSize) {
        val isShown = newSize.isStudyPaneShown
        val isPaneChanging = isShown != size.value.isStudyPaneShown
        if (isShown) {
            size.value = newSize
            if (isPaneChanging) {
                backStack.updateLayout(
                    isStudyPaneShown = true,
                    isClosingStudyPane = false,
                )
            }
        } else {
            if (isPaneChanging) {
                backStack.updateLayout(
                    isStudyPaneShown = false,
                    isClosingStudyPane = true,
                )
            }
            size.value = newSize
        }
    }

    // Why: the back swipe moves the stack directly, as NavDisplay's onBack does; the study beside a reader leaves with it.
    fun navigateBack() {
        backStack.navigateBack()
    }

    fun onReadingFractionCommit(fraction: Float) {
        panelHolder.viewModel.onReadingFractionChanged(fraction)
    }

    // Why: the tabs aren't on the shared back stack, so a tab switch is tracked as the Compose main screen does.
    fun onTabSelected(tab: MainNavRouteDestination) {
        trackDestination(tab)
    }

    fun dispose() {
        scope.cancel()
        panelHolder.clear()
    }

    private fun toState(
        routes: List<NavKey>,
        size: NativeRootSize,
    ): NativeRootState {
        // Why: a study that only came along with the pane never shows as a page of its own, as on Android.
        val shownRoutes = if (size.isStudyPaneShown) {
            routes
        } else {
            routes.toStackWithoutHiddenStudies(isClosingStudyPane = false)
        }
        entries = shownRoutes.toEntries(entries)
        val layout = entries.toRootLayout(
            isStudyPaneShown = size.isStudyPaneShown,
            routeOf = NativeRootEntry::route,
            isOverlay = { route ->
                screens.isOverlay(
                    route = route,
                    fitsWideDialog = size.fitsWideDialog,
                )
            },
            hidesOverlaysBelow = screens::isHidingOverlaysBelow,
        )
        return NativeRootState(
            entries = entries,
            pages = layout.pages,
            overlays = layout.overlays,
            isSelectionBeside = size.isSelectionBeside,
            studyPaneSupport = size.studyPaneSupport,
            isWide = size.isWide,
            isStudyPaneShown = size.isStudyPaneShown,
        )
    }

    // Why: an entry keeps its identity while its route stays, even when a route below it is swapped for another.
    private fun List<NavKey>.toEntries(previous: List<NativeRootEntry>): List<NativeRootEntry> {
        val unused = previous.toMutableList()
        return map { route ->
            val index = unused.indexOfFirst { entry -> entry.route == route }
            if (index >= 0) {
                unused.removeAt(index)
            } else {
                NativeRootEntry(
                    route = route,
                    screens = screens,
                    navigator = navigator,
                )
            }
        }
    }
}
