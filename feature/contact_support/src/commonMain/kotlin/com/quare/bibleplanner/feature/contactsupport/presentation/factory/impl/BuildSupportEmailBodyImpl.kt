package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.BuildSupportEmailBody
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import com.quare.bibleplanner.feature.contactsupport.presentation.model.toBundledString
import software.quare.loadable.valueOrNull

internal class BuildSupportEmailBodyImpl : BuildSupportEmailBody {
    override suspend fun invoke(state: ContactSupportUiState): String {
        val appVersionLabel = BundledStrings.diagnostics_app_version_label.read()
        val platformLabel = BundledStrings.diagnostics_platform_label.read()
        val platformValue = state.platform.toBundledString().read()
        val languageLabel = BundledStrings.diagnostics_language_label.read()
        val languageValue = state.selectedLanguage
            .valueOrNull()
            ?.toBundledString()
            ?.read()
            .orEmpty()
        val accountLabel = BundledStrings.diagnostics_account_label.read()
        val accountValue = when (val accountStatus = state.accountStatusModel) {
            is SupportAccountStatusModel.LoggedIn -> accountStatus.user.email

            SupportAccountStatusModel.LoggedOut, SupportAccountStatusModel.Loading, SupportAccountStatusModel.Error ->
                BundledStrings.diagnostics_account_not_connected.read()
        }
        val subscriptionLabel = BundledStrings.diagnostics_subscription_label.read()
        val subscriptionValue = state.subscriptionStatus
            .valueOrNull()
            ?.toBundledString()
            ?.read()
            .orEmpty()

        return buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("$appVersionLabel: ${state.appVersion}")
            appendLine("$platformLabel: $platformValue")
            appendLine("$languageLabel: $languageValue")
            appendLine("$accountLabel: $accountValue")
            append("$subscriptionLabel: $subscriptionValue")
        }
    }
}
