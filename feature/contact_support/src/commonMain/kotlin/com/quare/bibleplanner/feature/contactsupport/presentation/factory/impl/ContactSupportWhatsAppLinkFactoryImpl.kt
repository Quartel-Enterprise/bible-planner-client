package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.core.utils.mail.EncodeMailtoComponent
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportWhatsAppLinkFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState

internal class ContactSupportWhatsAppLinkFactoryImpl(
    private val encodeMailtoComponent: EncodeMailtoComponent,
) : ContactSupportWhatsAppLinkFactory {
    override suspend fun create(
        number: String,
        state: ContactSupportUiState,
    ): String {
        // Why: the account's email stays out, since a chat shows it to whoever sees the phone.
        val diagnostics = state.buildDiagnostics(hasAccount = false)
        val message = "${BundledStrings.contact_support_whatsapp_greeting.read()}\n\n$diagnostics"
        return "https://wa.me/$number?text=${encodeMailtoComponent(message)}"
    }
}
