package com.quare.bibleplanner.feature.deleteaccount.presentation.provider

import bibleplanner.feature.delete_account.generated.strings.BundledStrings

internal class GetConfirmationKeywordImpl : GetConfirmationKeyword {
    override suspend fun invoke(): String = BundledStrings.delete_account_confirmation_keyword.read()
}
