package com.quare.bibleplanner.core.mobileapp.di

import com.quare.bibleplanner.core.mobileapp.data.repository.MobileAppCalloutRepositoryImpl
import com.quare.bibleplanner.core.mobileapp.domain.repository.MobileAppCalloutRepository
import com.quare.bibleplanner.core.mobileapp.domain.usecase.DismissMobileAppCallout
import com.quare.bibleplanner.core.mobileapp.domain.usecase.ObserveMobileAppCalloutVisible
import com.quare.bibleplanner.core.mobileapp.domain.usecase.impl.DismissMobileAppCalloutUseCase
import com.quare.bibleplanner.core.mobileapp.domain.usecase.impl.ObserveMobileAppCalloutVisibleUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val mobileAppModule = module {
    singleOf(::MobileAppCalloutRepositoryImpl).bind<MobileAppCalloutRepository>()

    factoryOf(::ObserveMobileAppCalloutVisibleUseCase).bind<ObserveMobileAppCalloutVisible>()
    factoryOf(::DismissMobileAppCalloutUseCase).bind<DismissMobileAppCallout>()
}
