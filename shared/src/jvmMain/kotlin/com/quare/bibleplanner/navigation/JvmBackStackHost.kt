package com.quare.bibleplanner.navigation

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ShouldShowBibleUpdatePromptUseCase
import kotlinx.coroutines.CoroutineScope

// Why: the Windows app's bridge is another module, and a public hostBackStack would also be exported to Swift.
fun CoroutineScope.hostJvmBackStack(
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
