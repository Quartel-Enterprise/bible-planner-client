package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.toDayStudyNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiAction

// Why: the card's ViewModel leaves these to its UI.
internal fun Navigator.follow(
    action: DayStudyUiAction,
    route: DayNavRoute,
) {
    when (action) {
        DayStudyUiAction.NavigateToStudy -> navigate(route.toDayStudyNavRoute())

        DayStudyUiAction.NavigateToLoginWarning -> navigate(LoginWarningNavRoute(LoginWarningReason.DayStudy.key))

        DayStudyUiAction.NavigateToPaywall -> navigate(PaywallNavRoute(PaywallEntrySource.DAY_STUDY))

        DayStudyUiAction.ShowOffline,
        is DayStudyUiAction.ShowWaitForGenerations,
        -> Unit
    }
}
