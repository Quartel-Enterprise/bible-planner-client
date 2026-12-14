package com.quare.bibleplanner.feature.main.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.AreEpisodesAvailable
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.profile.domain.usecase.ObserveUserProfile
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationIcon
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationItemModel
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationItemPresentationModel
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiAction
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel internal constructor(
    getAppLanguageFlow: GetAppLanguageFlow,
    observeUserProfile: ObserveUserProfile,
    areEpisodesAvailable: AreEpisodesAvailable,
    trackEvent: TrackEvent,
) : TrackedViewModel<MainScreenUiEvent>(trackEvent) {
    val languageState: StateFlow<Language> = getAppLanguageFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Language.ENGLISH,
    )

    val uiAction: SharedFlow<MainScreenUiAction>
        field = MutableSharedFlow<MainScreenUiAction>()

    private val tabRoutes: List<MainNavRouteDestination> = toTabRoutes(areEpisodesAvailable())

    // Why: the tabs are known from the start, so only the profile's photo on the Profile tab waits for the profile.
    val mainNavigationItemModels: StateFlow<List<MainNavigationItemModel<MainNavRouteDestination>>> =
        observeUserProfile().map(::toMainNavigationItemModels).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = toMainNavigationItemModels(userProfile = null),
        )

    // Why: a restored tab this platform doesn't show (Episodes where the player can't stream) falls back to Plans.
    val settledTabRoutes: StateFlow<List<MainNavRouteDestination>> = MutableStateFlow(tabRoutes)

    // Why: SwiftUI can't collect a Flow; it observes the tabs and actions through these, built only when it asks.
    val stateWatcher: FlowWatcher<List<MainNavigationItemModel<MainNavRouteDestination>>> by lazy {
        FlowWatcher(mainNavigationItemModels, viewModelScope)
    }

    val actionWatcher: FlowWatcher<MainScreenUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    // Why: a UI that hasn't heard from it yet treats the list as unknown.
    val settledTabsWatcher: FlowWatcher<List<MainNavRouteDestination>> by lazy {
        FlowWatcher(settledTabRoutes, viewModelScope)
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
        }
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
