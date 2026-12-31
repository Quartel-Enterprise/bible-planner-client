package com.quare.bibleplanner.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ShouldShowBibleUpdatePromptUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

/*
 * Why: every host that draws AppBackStack outside Compose (the web's NavigationPresenter, the SwiftUI root's
 * NativeRootNavigation) follows the Navigator's commands and tracks each new top entry, as AndroidRootNavDisplay does,
 * so a change to either lands in both. onNewTop runs after the tracking, for what the host does on a new top.
 */
internal fun CoroutineScope.hostBackStack(
    backStack: AppBackStack,
    navigator: Navigator,
    trackDestination: TrackDestination,
    onNewTop: (NavKey) -> Unit,
) {
    launch { backStack.follow(navigator.commands) }
    launch {
        backStack.entries
            .map { routes -> routes.last() }
            .distinctUntilChanged()
            .collect { top ->
                trackDestination(top)
                onNewTop(top)
            }
    }
}

/*
 * Why: what PendingBibleUpdatesPromptEffect does on Android, for the hosts outside Compose: once per host,
 * it opens the pending Bible updates prompt when there are new revisions to offer.
 */
internal fun CoroutineScope.promptPendingBibleUpdates(
    shouldShowBibleUpdatePrompt: ShouldShowBibleUpdatePromptUseCase,
    navigator: Navigator,
) {
    launch {
        if (shouldShowBibleUpdatePrompt()) navigator.navigate(PendingBibleUpdatesNavRoute)
    }
}

/*
 * Why: the web's and the Windows app's bridges are modules of their own, so their hosts reach the two above through
 * this one, which does nothing more on a new top. Hidden from Swift, whose root hosts the stack from this module.
 * A page or a process calls it once, from its bridge: a second host would follow every command of the Navigator again.
 */
@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
fun CoroutineScope.hostBridgeBackStack(
    backStack: AppBackStack,
    navigator: Navigator,
    trackDestination: TrackDestination,
    shouldShowBibleUpdatePrompt: ShouldShowBibleUpdatePromptUseCase,
) {
    hostBackStack(
        backStack = backStack,
        navigator = navigator,
        trackDestination = trackDestination,
        onNewTop = {},
    )
    promptPendingBibleUpdates(
        shouldShowBibleUpdatePrompt = shouldShowBibleUpdatePrompt,
        navigator = navigator,
    )
}
