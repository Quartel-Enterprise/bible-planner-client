package com.quare.bibleplanner.feature.contactsupport.di

import com.quare.bibleplanner.feature.contactsupport.domain.usecase.ObserveSupportWhatsAppNumber
import com.quare.bibleplanner.feature.contactsupport.domain.usecase.impl.ObserveSupportWhatsAppNumberUseCase
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.BuildSupportEmailBody
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportMailtoFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportUiStateFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportWhatsAppLinkFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl.BuildSupportEmailBodyImpl
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl.ContactSupportMailtoFactoryImpl
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl.ContactSupportWhatsAppLinkFactoryImpl
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val contactSupportModule = module {
    factoryOf(::ContactSupportUiStateFactory)
    factoryOf(::BuildSupportEmailBodyImpl).bind<BuildSupportEmailBody>()
    factoryOf(::ContactSupportMailtoFactoryImpl).bind<ContactSupportMailtoFactory>()
    factoryOf(::ContactSupportWhatsAppLinkFactoryImpl).bind<ContactSupportWhatsAppLinkFactory>()
    factoryOf(::ObserveSupportWhatsAppNumberUseCase).bind<ObserveSupportWhatsAppNumber>()
    viewModelOf(::ContactSupportViewModel)
}
