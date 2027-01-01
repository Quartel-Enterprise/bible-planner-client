package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import com.quare.bibleplanner.feature.contactsupport.presentation.model.toBundledString
import software.quare.loadable.valueOrNull

internal suspend fun ContactSupportUiState.buildDiagnostics(hasAccount: Boolean): String {
    val languageValue = selectedLanguage
        .valueOrNull()
        ?.toBundledString()
        ?.read()
        .orEmpty()
    val subscriptionValue = subscriptionStatus
        .valueOrNull()
        ?.toBundledString()
        ?.read()
        .orEmpty()
    return buildList {
        add("---")
        add("${BundledStrings.diagnostics_app_version_label.read()}: $appVersion")
        add("${BundledStrings.diagnostics_platform_label.read()}: ${platform.toBundledString().read()}")
        add("${BundledStrings.diagnostics_language_label.read()}: $languageValue")
        if (hasAccount) {
            add("${BundledStrings.diagnostics_account_label.read()}: ${accountStatusModel.readAccount()}")
        }
        add("${BundledStrings.diagnostics_subscription_label.read()}: $subscriptionValue")
    }.joinToString(separator = "\n")
}

private suspend fun SupportAccountStatusModel.readAccount(): String = when (this) {
    is SupportAccountStatusModel.LoggedIn -> user.email

    SupportAccountStatusModel.LoggedOut, SupportAccountStatusModel.Loading, SupportAccountStatusModel.Error ->
        BundledStrings.diagnostics_account_not_connected.read()
}
