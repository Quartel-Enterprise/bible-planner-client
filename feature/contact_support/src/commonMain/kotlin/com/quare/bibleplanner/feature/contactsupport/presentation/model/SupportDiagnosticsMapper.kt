package com.quare.bibleplanner.feature.contactsupport.presentation.model

import bibleplanner.feature.contact_support.generated.resources.Res
import bibleplanner.feature.contact_support.generated.resources.diagnostics_subscription_free
import bibleplanner.feature.contact_support.generated.resources.diagnostics_subscription_pro
import bibleplanner.feature.contact_support.generated.resources.platform_android
import bibleplanner.feature.contact_support.generated.resources.platform_desktop
import bibleplanner.feature.contact_support.generated.resources.platform_ios
import bibleplanner.feature.contact_support.generated.resources.platform_web
import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import org.jetbrains.compose.resources.StringResource

internal fun Platform.toStringResource(): StringResource = when (this) {
    Platform.Android -> Res.string.platform_android
    Platform.Ios -> Res.string.platform_ios
    is Platform.Desktop -> Res.string.platform_desktop
    Platform.Web -> Res.string.platform_web
}

internal fun SubscriptionStatus.toStringResource(): StringResource = when (this) {
    SubscriptionStatus.Free -> Res.string.diagnostics_subscription_free
    is SubscriptionStatus.Pro -> Res.string.diagnostics_subscription_pro
}

internal fun Platform.toBundledString(): BundledString = when (this) {
    Platform.Android -> BundledStrings.platform_android
    Platform.Ios -> BundledStrings.platform_ios
    is Platform.Desktop -> BundledStrings.platform_desktop
    Platform.Web -> BundledStrings.platform_web
}

internal fun SubscriptionStatus.toBundledString(): BundledString = when (this) {
    SubscriptionStatus.Free -> BundledStrings.diagnostics_subscription_free
    is SubscriptionStatus.Pro -> BundledStrings.diagnostics_subscription_pro
}

internal fun Language.toBundledString(): BundledString = when (this) {
    Language.ENGLISH -> BundledStrings.diagnostics_language_english
    Language.PORTUGUESE_BRAZIL -> BundledStrings.diagnostics_language_portuguese_brazil
    Language.SPANISH -> BundledStrings.diagnostics_language_spanish
}
