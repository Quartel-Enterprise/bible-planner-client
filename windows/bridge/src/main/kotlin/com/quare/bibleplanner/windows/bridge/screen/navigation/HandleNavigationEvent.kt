package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiEvent

internal class HandleNavigationEvent(
    private val backStack: AppBackStack,
    private val routeRegistry: RouteRegistry,
    private val trackDestination: TrackDestination,
    private val trackEvent: TrackEvent,
) {
    operator fun invoke(event: NavigationEvent) {
        when (event) {
            // Why: an entry that left meanwhile is already closed.
            is NavigationEvent.Close -> routeRegistry.findRoute(event.route)?.let { route ->
                backStack.execute(NavigationCommand.Close(route))
            }

            is NavigationEvent.ShowTab -> trackDestination(event.tab.destination)

            is NavigationEvent.ClickTab -> trackClick(event.tab)

            is NavigationEvent.ReportAiContent -> trackEvent(
                name = event.step.eventName,
                params = mapOf(AnalyticsParams.SOURCE to event.source.key),
            )
        }
    }

    // Why: the event the other platforms' main screen sends, whose ViewModel has nothing else to do here.
    private fun trackClick(tab: MainTab) {
        val analytics = MainScreenUiEvent.BottomNavItemClicked(tab.destination).analytics
        if (analytics is EventAnalytics.Track.Automatic) {
            trackEvent(
                name = analytics.name,
                params = analytics.params,
            )
        }
    }
}
