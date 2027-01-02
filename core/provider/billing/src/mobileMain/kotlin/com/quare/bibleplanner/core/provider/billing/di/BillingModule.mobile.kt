package com.quare.bibleplanner.core.provider.billing.di

import com.quare.bibleplanner.core.prostatus.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.data.catalog.createAppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.source.BillingCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccount
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccountImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultMobileUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPlanChangePurchaseResultMobileUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPlanChangePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultMobileUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultMobileUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.InitializeBillingMobileUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.InitializeBillingUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserMobileUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatusUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpression
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpressionMobileUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.PackageMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionStatusMapper
import com.revenuecat.purchases.kmp.Purchases
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

actual val billingProviderModule = module {
    includes(storeBillingModule)
    single<Purchases> { Purchases.sharedInstance }
    singleOf(::BillingCustomerInfoSource)
    factoryOf(::StoreSubscriptionStatusMapper)
    factoryOf(::PackageMapper)
    single<AppSubscriptionCatalog> { createAppSubscriptionCatalog() }
    factoryOf(::GetPlanChangePurchaseResultMobileUseCase).bind<GetPlanChangePurchaseResultUseCase>()
    factoryOf(::GetPurchaseResultMobileUseCase).bind<GetPurchaseResultUseCase>()
    factoryOf(::GetOfferingsResultMobileUseCase).bind<GetOfferingsResultUseCase>()
    factoryOf(::GetRestorePurchaseResultMobileUseCase).bind<GetRestorePurchaseResultUseCase>()
    factoryOf(::InitializeBillingMobileUseCase).bind<InitializeBillingUseCase>()
    factoryOf(::IsProUserMobileUseCase).bind<IsProUserUseCase>()
    factoryOf(::ObserveStoreSubscriptionStatusUseCase).bind<ObserveStoreSubscriptionStatus>()
    factoryOf(::BillingUserAccountImpl).bind<BillingUserAccount>()
    factoryOf(::TrackCustomPaywallImpressionMobileUseCase).bind<TrackCustomPaywallImpression>()
}
