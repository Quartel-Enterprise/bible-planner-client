package com.quare.bibleplanner.feature.mobileapp.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppStoreLinkUseCase
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiAction
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

class MobileAppViewModel(
    private val getAppStoreLink: GetAppStoreLinkUseCase,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
) : TrackedViewModel<MobileAppUiEvent>(trackEvent) {
    val uiAction: SharedFlow<MobileAppUiAction>
        field = MutableSharedFlow<MobileAppUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through this, built only when it asks for it.
    val actionWatcher: FlowWatcher<MobileAppUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: MobileAppUiEvent) {
        when (event) {
            // Why: the dialog stays open, so the user can still scan the code or open the other store.
            is MobileAppUiEvent.StoreClick -> viewModelScope.launch {
                uiAction.emit(MobileAppUiAction.OpenLink(getAppStoreLink(event.store)))
            }

            MobileAppUiEvent.Dismiss -> navigator.navigateBackFrom(MobileAppNavRoute)
        }
    }
}
