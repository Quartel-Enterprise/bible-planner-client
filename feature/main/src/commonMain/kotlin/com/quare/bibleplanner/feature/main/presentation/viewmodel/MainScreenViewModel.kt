package com.quare.bibleplanner.feature.main.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.AreEpisodesAvailable
import com.quare.bibleplanner.core.mobileapp.domain.usecase.DismissMobileAppCallout
import com.quare.bibleplanner.core.mobileapp.domain.usecase.ObserveMobileAppCalloutVisible
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.flow.emitWhenSubscribed
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.profile.domain.usecase.ObserveUserProfile
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationIcon
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationItemModel
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationItemPresentationModel
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiAction
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel internal constructor(
    private val dismissMobileAppCallout: DismissMobileAppCallout,
    private val navigator: Navigator,
    getAppLanguageFlow: GetAppLanguageFlow,
    observeUserProfile: ObserveUserProfile,
    areEpisodesAvailable: AreEpisodesAvailable,
    mainTabRequests: MainTabRequests,
    observeMobileAppCalloutVisible: ObserveMobileAppCalloutVisible,
    trackEvent: TrackEvent,
) : TrackedViewModel<MainScreenUiEvent>(trackEvent) {
    val languageState: StateFlow<Language> = getAppLanguageFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Language.ENGLISH,
    )

    val uiAction: SharedFlow<MainScreenUiAction>
        field = MutableSharedFlow<MainScreenUiAction>()
    private var isMobileAppCalloutDismissed = false

    // Why: fixed for the platform, so the tab host builds its back stacks from it once.
    val tabRoutes: List<MainNavRouteDestination> = toTabRoutes(areEpisodesAvailable())

    // Why: the tabs are known from the start, so only the profile's photo on the Profile tab waits for the profile.
    val mainNavigationItemModels: StateFlow<List<MainNavigationItemModel<MainNavRouteDestination>>> =
        observeUserProfile().map(::toMainNavigationItemModels).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = toMainNavigationItemModels(userProfile = null),
        )

    // Why: hidden until the stored answer is read, so a callout the user dismissed never flashes at launch.
    val isMobileAppCalloutVisible: StateFlow<Boolean> = observeMobileAppCalloutVisible().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    // Why: SwiftUI can't collect a Flow; it observes the tabs and actions through these, built only when it asks.
    val stateWatcher: FlowWatcher<List<MainNavigationItemModel<MainNavRouteDestination>>> by lazy {
        FlowWatcher(mainNavigationItemModels, viewModelScope)
    }

    val actionWatcher: FlowWatcher<MainScreenUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    val mobileAppCalloutWatcher: FlowWatcher<Boolean> by lazy {
        FlowWatcher(isMobileAppCalloutVisible, viewModelScope)
    }

    init {
        /*
         * Why: a tab asked for while no UI watches the actions (a share link at launch, or the main screen covered by
         * a player that stops its collector) waits for the next watcher instead of being lost.
         */
        viewModelScope.launch {
            mainTabRequests.pending.filterNotNull().collect { tab ->
                uiAction.emitWhenSubscribed(MainScreenUiAction.NavigateToBottomRoute(tab))
                mainTabRequests.markApplied(tab)
            }
        }
    }

    override fun handleEvent(event: MainScreenUiEvent) {
        when (event) {
            is MainScreenUiEvent.BottomNavItemClicked -> {
                emitAction(
                    MainScreenUiAction.NavigateToBottomRoute(
                        event.route,
                    ),
                )
            }

            MainScreenUiEvent.MobileAppCalloutClicked -> navigator.navigate(MobileAppNavRoute)

            MainScreenUiEvent.MobileAppCalloutDismissed -> mobileAppCalloutDismissed()
        }
    }

    // Why: a second click on the X lands before the stored answer hides the callout, and would be tracked twice.
    private fun mobileAppCalloutDismissed() {
        if (isMobileAppCalloutDismissed) return
        isMobileAppCalloutDismissed = true
        trackEvent(
            name = AnalyticsEventNames.MOBILE_APP_CALLOUT_DISMISSED,
            params = emptyMap(),
        )
        viewModelScope.launch { dismissMobileAppCallout() }
    }

    private fun emitAction(action: MainScreenUiAction) {
        viewModelScope.launch {
            uiAction.emit(action)
        }
    }

    private fun toMainNavigationItemModels(
        userProfile: UserProfile?,
    ): List<MainNavigationItemModel<MainNavRouteDestination>> =
        tabRoutes.map { route -> route.toMainNavigationItemModel(userProfile) }

    // Why: the Episodes tab sits between Books and Profile only where episodes can play on this device.
    private fun toTabRoutes(areEpisodesAvailable: Boolean): List<MainNavRouteDestination> = listOfNotNull(
        MainNavRouteDestination.Plans,
        MainNavRouteDestination.Books,
        MainNavRouteDestination.Episodes.takeIf { areEpisodesAvailable },
        MainNavRouteDestination.Profile,
    )

    private fun MainNavRouteDestination.toMainNavigationItemModel(
        userProfile: UserProfile?,
    ): MainNavigationItemModel<MainNavRouteDestination> = MainNavigationItemModel(
        route = this,
        presentationModel = when (this) {
            MainNavRouteDestination.Plans -> MainNavigationItemPresentationModel(
                icon = MainNavigationIcon.Default,
                testTag = PLANS_TAB_TAG,
            )

            MainNavRouteDestination.Books -> MainNavigationItemPresentationModel(
                icon = MainNavigationIcon.Default,
                testTag = BOOKS_TAB_TAG,
            )

            MainNavRouteDestination.Episodes -> MainNavigationItemPresentationModel(
                icon = MainNavigationIcon.Default,
                testTag = EPISODES_TAB_TAG,
            )

            MainNavRouteDestination.Profile -> MainNavigationItemPresentationModel(
                icon = MainNavigationIcon.Profile(
                    avatar = userProfile?.avatar ?: AvatarSource.None,
                    displayName = userProfile?.displayName,
                ),
                testTag = PROFILE_TAB_TAG,
            )
        },
    )

    private companion object {
        const val PLANS_TAB_TAG = "plans_tab"
        const val BOOKS_TAB_TAG = "books_tab"
        const val EPISODES_TAB_TAG = "episodes_tab"
        const val PROFILE_TAB_TAG = "profile_tab"
    }
}
