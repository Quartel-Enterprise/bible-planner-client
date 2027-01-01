package com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.support.SupportContact
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportMailtoFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportUiStateFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportWhatsAppLinkFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ContactSupportViewModel internal constructor(
    private val mailtoFactory: ContactSupportMailtoFactory,
    private val whatsAppLinkFactory: ContactSupportWhatsAppLinkFactory,
    private val navigator: Navigator,
    uiStateFactory: ContactSupportUiStateFactory,
    trackEvent: TrackEvent,
) : TrackedViewModel<ContactSupportUiEvent>(trackEvent) {
    val uiAction: SharedFlow<ContactSupportUiAction>
        field = MutableSharedFlow<ContactSupportUiAction>()
    val uiState: StateFlow<ContactSupportUiState>
        field = MutableStateFlow(uiStateFactory.createInitialState())

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ContactSupportUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ContactSupportUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    init {
        observe(uiStateFactory.create()) { state ->
            uiState.value = state
        }
    }

    override fun handleEvent(event: ContactSupportUiEvent) {
        when (event) {
            ContactSupportUiEvent.OnDismiss -> navigator.navigateBack()

            ContactSupportUiEvent.OnSendEmailClick -> sendSupportEmailClick()

            ContactSupportUiEvent.OnWhatsAppClick -> openWhatsApp()

            ContactSupportUiEvent.OnCopyEmailClick -> {
                viewModelScope.launch {
                    uiAction.emit(ContactSupportUiAction.Copy(SupportContact.EMAIL))
                    uiAction.emit(ContactSupportUiAction.NotifyEmailCopied)
                }
            }
        }
    }

    private fun sendSupportEmailClick() {
        val state = uiState.value
        trackEvent(
            name = AnalyticsEventNames.CONTACT_SUPPORT_EMAIL_OPENED,
            params = state.toContactParams(),
        )
        viewModelScope.launch {
            val mailto = mailtoFactory.create(state)
            uiAction.emit(ContactSupportUiAction.OpenLink(mailto))
        }
    }

    private fun openWhatsApp() {
        val state = uiState.value
        // Why: remote config can turn WhatsApp off while the button is still on screen, and the email still answers.
        val number = state.whatsAppNumber ?: return sendSupportEmailClick()
        trackEvent(
            name = AnalyticsEventNames.CONTACT_SUPPORT_WHATSAPP_OPENED,
            params = state.toContactParams(),
        )
        viewModelScope.launch {
            val url = whatsAppLinkFactory.create(
                number = number,
                state = state,
            )
            uiAction.emit(ContactSupportUiAction.OpenWhatsApp(url))
        }
    }

    private fun ContactSupportUiState.toContactParams(): Map<String, Any> = buildMap {
        accountStatusModel.toIsLoggedIn()?.let { put(AnalyticsParams.IS_LOGGED_IN, it) }
        isPro?.let { put(AnalyticsParams.IS_PRO, it) }
    }

    private fun SupportAccountStatusModel.toIsLoggedIn(): Boolean? = when (this) {
        is SupportAccountStatusModel.LoggedIn -> true
        SupportAccountStatusModel.LoggedOut -> false
        SupportAccountStatusModel.Loading, SupportAccountStatusModel.Error -> null
    }

    private fun emitAction(action: ContactSupportUiAction) {
        viewModelScope.launch {
            uiAction.emit(action)
        }
    }
}
