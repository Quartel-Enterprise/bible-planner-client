package com.quare.bibleplanner.feature.contactsupport.domain.usecase.impl

import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveStringRemoteConfig
import com.quare.bibleplanner.core.utils.locale.isPortugueseBrazil
import com.quare.bibleplanner.feature.contactsupport.domain.usecase.ObserveSupportWhatsAppNumber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// Why: who answers on WhatsApp does it in Portuguese. An empty number in remote config turns the channel off.
internal class ObserveSupportWhatsAppNumberUseCase(
    private val observeStringRemoteConfig: ObserveStringRemoteConfig,
    private val getAppLanguageFlow: GetAppLanguageFlow,
) : ObserveSupportWhatsAppNumber {
    override fun invoke(): Flow<String?> = combine(
        observeStringRemoteConfig(NUMBER_KEY),
        getAppLanguageFlow(),
    ) { number, language ->
        // Why: wa.me takes digits only, and the console may hold the number as people write it, "+55 31 …".
        number
            .filter { char ->
                char in '0'..'9'
            }.takeIf { digits -> digits.isNotEmpty() && language.isPortugueseBrazil }
    }

    private companion object {
        const val NUMBER_KEY = "support_whatsapp_number"
    }
}
