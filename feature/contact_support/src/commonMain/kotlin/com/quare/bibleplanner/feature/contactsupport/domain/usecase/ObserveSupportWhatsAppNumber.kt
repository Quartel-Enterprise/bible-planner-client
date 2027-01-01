package com.quare.bibleplanner.feature.contactsupport.domain.usecase

import kotlinx.coroutines.flow.Flow

// Why: null where support isn't offered on WhatsApp, which then leaves the screen with the email alone.
internal fun interface ObserveSupportWhatsAppNumber {
    operator fun invoke(): Flow<String?>
}
