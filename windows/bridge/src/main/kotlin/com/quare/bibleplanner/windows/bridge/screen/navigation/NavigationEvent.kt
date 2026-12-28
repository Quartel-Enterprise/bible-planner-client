package com.quare.bibleplanner.windows.bridge.screen.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface NavigationEvent {
    // Why: names the entry, since another may have reached the top of the stack before this event arrives.
    @Serializable
    @SerialName("close")
    data class Close(
        val route: Int,
    ) : NavigationEvent

    // Why: the tabs aren't on the shared back stack, so the app tells which one it shows, for the analytics.
    @Serializable
    @SerialName("showTab")
    data class ShowTab(
        val tab: MainTab,
    ) : NavigationEvent

    // Why: also for the tab already picked, which shows nothing new.
    @Serializable
    @SerialName("clickTab")
    data class ClickTab(
        val tab: MainTab,
    ) : NavigationEvent

    // Why: only this app has the report, so no shared ViewModel hears of it. The text reported never crosses.
    @Serializable
    @SerialName("reportAiContent")
    data class ReportAiContent(
        val source: AiContentSource,
        val step: AiReportStep,
    ) : NavigationEvent
}
