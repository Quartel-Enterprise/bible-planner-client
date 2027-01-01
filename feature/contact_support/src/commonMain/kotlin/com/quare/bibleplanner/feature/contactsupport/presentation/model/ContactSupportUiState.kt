package com.quare.bibleplanner.feature.contactsupport.presentation.model

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import software.quare.loadable.Loadable
import software.quare.loadable.loadedOrNull

data class ContactSupportUiState(
    val accountStatusModel: SupportAccountStatusModel,
    val subscriptionStatus: Loadable<SubscriptionStatus?>,
    val selectedLanguage: Loadable<Language>,
    val appVersion: String,
    val platform: Platform,
    // Why: digits only, and null where support is by email alone.
    val whatsAppNumber: String?,
) {
    // Why: null while the subscription loads.
    val isPro: Boolean?
        get() = subscriptionStatus.loadedOrNull()?.let { loaded -> loaded.value is SubscriptionStatus.Pro }

    val hasWhatsApp: Boolean
        get() = whatsAppNumber != null
}
