package com.quare.bibleplanner.nativeui.root

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport
import com.quare.bibleplanner.core.model.navigation.toRootLayout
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
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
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
        ),
    )
    private val isStudyPaneShown = MutableStateFlow(false)
    private var entries: List<NativeRootEntry> = emptyList()

    val stateWatcher: FlowWatcher<NativeRootState> = FlowWatcher(
        flow = combine(
            flow = backStack.entries,
            flow2 = size,
            flow3 = isStudyPaneShown,
            transform = ::toState,
        ),
        scope = scope,
    )

    // Why: the share of the width the reader keeps beside its study, which the user drags and the app keeps.
    val readingFractionWatcher: FlowWatcher<Float> = FlowWatcher(
        flow = panelHolder.viewModel.savedReadingFraction.map { savedFraction ->
            savedFraction ?: DayStudyPanelRatio.DEFAULT
        },
        scope = scope,
    )

    val minReadingFraction: Float = DayStudyPanelRatio.MIN

    val maxReadingFraction: Float = MAX_READING_FRACTION

    init {
        scope.hostBackStack(
            backStack = backStack,
            navigator = navigator,
            trackDestination = trackDestination,
            // Why: as AndroidRootNavDisplay does on each new top, so a reader opened wide gets its study.
            onNewTop = {
                backStack.updateLayout(
                    isStudyPaneShown = isStudyPaneShown.value,
                    isClosingStudyPane = false,
                )
            },
        )
        scope.promptPendingBibleUpdates(
            shouldShowBibleUpdatePrompt = koin.get<ShouldShowBibleUpdatePromptUseCase>(),
            navigator = navigator,
        )
        scope.launch {
            panelHolder.viewModel.isStudyPaneOpen
                .filterNotNull()
                .collect { isOpen ->
                    updateStudyPane(
                        isWide = size.value.isWide,
                        isPaneOpen = isOpen,
                    )
                }
        }
    }

    /*
     * Why: wide is wider than 700 points, which is also where the study may sit beside the reader while its pane is
     * open; a window too narrow for the pane drops the study in it. A window that is wide and tall enough also draws
     * the day as a dialog.
     */
    fun onLayoutChange(
        isWide: Boolean,
        fitsWideDialog: Boolean,
    ) {
        updateStudyPane(
            isWide = isWide,
            isPaneOpen = panelHolder.viewModel.isStudyPaneOpen.value == true,
        )
        size.value = NativeRootSize(
            isWide = isWide,
            fitsWideDialog = fitsWideDialog,
        )
    }

    private fun updateStudyPane(
        isWide: Boolean,
        isPaneOpen: Boolean,
    ) {
        val support = if (isWide) StudyPaneSupport.TOGGLEABLE else StudyPaneSupport.UNAVAILABLE
        val isShown = support.isPaneShown(isPaneOpen)
        if (isShown == isStudyPaneShown.value) return
        backStack.updateLayout(
            isStudyPaneShown = isShown,
            isClosingStudyPane = !isShown,
        )
        isStudyPaneShown.value = isShown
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
        isStudyPaneShown: Boolean,
    ): NativeRootState {
        entries = routes.toEntries(entries)
        val layout = entries.toRootLayout(
            isStudyPaneShown = isStudyPaneShown,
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
            isWide = size.isWide,
            isStudyPaneShown = isStudyPaneShown,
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

    private companion object {
        // Why: the divider's limit on Apple's windows, narrower than the shared one until they place the pane by width.
        const val MAX_READING_FRACTION = 0.6f
    }
}
