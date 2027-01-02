package com.quare.bibleplanner.feature.paymentfailed.di

import com.quare.bibleplanner.feature.paymentfailed.data.PaymentFailedPreferencesImpl
import com.quare.bibleplanner.feature.paymentfailed.domain.PaymentFailedPreferences
import com.quare.bibleplanner.feature.paymentfailed.domain.usecase.ObservePaymentFailedNotice
import com.quare.bibleplanner.feature.paymentfailed.domain.usecase.impl.ObservePaymentFailedNoticeUseCase
import com.quare.bibleplanner.feature.paymentfailed.presentation.viewmodel.PaymentFailedViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val paymentFailedModule = module {
    singleOf(::PaymentFailedPreferencesImpl).bind<PaymentFailedPreferences>()
    factoryOf(::ObservePaymentFailedNoticeUseCase).bind<ObservePaymentFailedNotice>()
    viewModelOf(::PaymentFailedViewModel)
}
