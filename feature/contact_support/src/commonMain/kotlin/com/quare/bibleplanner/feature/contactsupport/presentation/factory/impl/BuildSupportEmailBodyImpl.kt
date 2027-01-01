package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import com.quare.bibleplanner.feature.contactsupport.presentation.factory.BuildSupportEmailBody
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState

internal class BuildSupportEmailBodyImpl : BuildSupportEmailBody {
    override suspend fun invoke(state: ContactSupportUiState): String =
        "\n\n${state.buildDiagnostics(hasAccount = true)}"
}
