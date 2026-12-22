package com.quare.bibleplanner.tools.agentcli.fake

import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport

internal sealed interface DayScreenUiEvent {
    data object OnBackClick : DayScreenUiEvent

    data object OnCount : DayScreenUiEvent

    data class OnWidthClassChanged(
        val isWide: Boolean,
    ) : DayScreenUiEvent

    data class OnShownChange(
        val isShown: Boolean,
    ) : DayScreenUiEvent

    data class OnStudyPaneSupportChanged(
        val support: StudyPaneSupport,
    ) : DayScreenUiEvent
}
