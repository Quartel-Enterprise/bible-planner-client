package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiAction
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiEvent
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportContact
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiAction
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiEvent
import software.quare.loadable.loadedOrNull
import software.quare.loadable.valueOrNull
import kotlin.io.encoding.Base64

internal class HelpMapper {
    fun mapSupport(state: ContactSupportUiState): SupportState = SupportState(
        email = SupportContact.EMAIL,
        appVersion = state.appVersion,
        locale = state.selectedLanguage.valueOrNull()?.toLocaleTag(),
        accountEmail = (state.accountStatusModel as? SupportAccountStatusModel.LoggedIn)?.user?.email,
        isPro = state.subscriptionStatus.loadedOrNull()?.let { loaded -> loaded.value is SubscriptionStatus.Pro },
    )

    fun mapSupportEvent(event: SupportEvent): ContactSupportUiEvent = when (event) {
        SupportEvent.Write -> ContactSupportUiEvent.OnSendEmailClick
        SupportEvent.Copy -> ContactSupportUiEvent.OnCopyEmailClick
        SupportEvent.Cancel -> ContactSupportUiEvent.OnDismiss
    }

    // Why: null for the notice of the copy, which the app gives once it did copy.
    fun mapSupportActionOrNull(action: ContactSupportUiAction): SupportAction? = when (action) {
        is ContactSupportUiAction.OpenLink -> SupportAction.Write(action.url)
        is ContactSupportUiAction.Copy -> SupportAction.Copy(action.text)
        ContactSupportUiAction.NotifyEmailCopied -> null
    }

    fun mapWatch(state: ConnectWatchUiState): WatchState = WatchState(
        code = state.code,
        status = state.status,
        canConnect = state.isConnectEnabled,
        isBusy = state.isBusy,
    )

    fun mapWatchEvent(event: WatchEvent): ConnectWatchUiEvent = when (event) {
        is WatchEvent.ChangeCode -> ConnectWatchUiEvent.OnCodeChange(event.text)
        WatchEvent.Connect -> ConnectWatchUiEvent.OnConnectClick
        WatchEvent.Cancel -> ConnectWatchUiEvent.OnDismiss
    }

    fun mapWatchAction(action: ConnectWatchUiAction): WatchAction = when (action) {
        is ConnectWatchUiAction.NotifyConnected -> WatchAction.Connected(action.deviceName)
    }

    suspend fun mapMobileApp(loadQrCode: suspend () -> ByteArray): MobileAppState = MobileAppState(
        qrCode = suspendRunCatching { loadQrCode() }.getOrNull()?.let(Base64::encode),
    )

    fun mapMobileAppEvent(event: MobileAppEvent): MobileAppUiEvent = when (event) {
        is MobileAppEvent.OpenStore -> MobileAppUiEvent.StoreClick(event.store)
        MobileAppEvent.Cancel -> MobileAppUiEvent.Dismiss
    }

    fun mapMobileAppAction(action: MobileAppUiAction): LinkAction = when (action) {
        is MobileAppUiAction.OpenLink -> LinkAction.OpenLink(action.url)
    }
}
