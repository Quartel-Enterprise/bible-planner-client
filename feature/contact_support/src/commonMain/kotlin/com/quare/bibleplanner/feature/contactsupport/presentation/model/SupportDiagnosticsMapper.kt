package com.quare.bibleplanner.feature.contactsupport.presentation.model

import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language

internal fun Platform.toBundledString(): BundledString = when (this) {
    Platform.Android -> BundledStrings.platform_android
    Platform.Ios -> BundledStrings.platform_ios
    Platform.Desktop.Windows -> BundledStrings.platform_windows
    Platform.Desktop.MacOs -> BundledStrings.platform_macos
    Platform.Desktop.Linux -> BundledStrings.platform_desktop
    Platform.Web -> BundledStrings.platform_web
}

internal fun SubscriptionStatus.toBundledString(): BundledString = when (this) {
    SubscriptionStatus.Free,
    is SubscriptionStatus.EndedByFailedPayment,
    -> BundledStrings.diagnostics_subscription_free

    is SubscriptionStatus.Pro -> BundledStrings.diagnostics_subscription_pro
}

internal fun Language.toBundledString(): BundledString = when (this) {
    Language.ENGLISH -> BundledStrings.diagnostics_language_english
    Language.PORTUGUESE_BRAZIL -> BundledStrings.diagnostics_language_portuguese_brazil
    Language.SPANISH -> BundledStrings.diagnostics_language_spanish
}
