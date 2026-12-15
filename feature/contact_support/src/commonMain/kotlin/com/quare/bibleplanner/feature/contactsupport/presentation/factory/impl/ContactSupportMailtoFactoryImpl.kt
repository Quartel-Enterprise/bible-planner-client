package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportContact
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.BuildSupportEmailBody
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportMailtoFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.EncodeMailtoComponent
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState

internal class ContactSupportMailtoFactoryImpl(
    private val buildSupportEmailBody: BuildSupportEmailBody,
    private val encodeMailtoComponent: EncodeMailtoComponent,
) : ContactSupportMailtoFactory {
    override suspend fun create(state: ContactSupportUiState): String {
        val subject = BundledStrings.contact_support_email_subject.read()
        val body = buildSupportEmailBody(state)
        return "mailto:${SupportContact.EMAIL}" +
            "?subject=${encodeMailtoComponent(subject)}" +
            "&body=${encodeMailtoComponent(body)}"
    }
}
