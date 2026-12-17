package com.quare.bibleplanner.core.provider.billing.di

import com.quare.bibleplanner.core.provider.billing.data.catalog.createMacSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStorePackageMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.source.MacStoreCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccount
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccountMac
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPlanChangePurchaseResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPlanChangePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.InitializeBillingUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatusMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpression
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: MacStoreBilling, the Swift side over RevenueCat's Apple SDK, is bound by initializeKoinForMacos.
actual val billingProviderModule = module {
    includes(storeBillingModule)
    singleOf(::MacStoreCustomerInfoSource)
    factoryOf(::MacStoreErrorMapper)
    factoryOf(::MacStorePackageMapper)
    factoryOf(::MacStoreSubscriptionStatusMapper)
    single<AppSubscriptionCatalog> { createMacSubscriptionCatalog() }
    factoryOf(::GetPlanChangePurchaseResultMacUseCase).bind<GetPlanChangePurchaseResultUseCase>()
    factoryOf(::GetOfferingsResultMacUseCase).bind<GetOfferingsResultUseCase>()
    factoryOf(::GetPurchaseResultMacUseCase).bind<GetPurchaseResultUseCase>()
    factoryOf(::GetRestorePurchaseResultMacUseCase).bind<GetRestorePurchaseResultUseCase>()
    factoryOf(::IsProUserMacUseCase).bind<IsProUserUseCase>()
    factoryOf(::ObserveStoreSubscriptionStatusMacUseCase).bind<ObserveStoreSubscriptionStatus>()
    factoryOf(::BillingUserAccountMac).bind<BillingUserAccount>()
    // Why: RevenueCat's Apple SDK fetches the customer as soon as configureMacStoreBilling sets it up.
    factory {
        InitializeBillingUseCase {
        }
    }
    // Why: RevenueCat's custom paywall impressions are a feature of its Kotlin SDK, which the Mac doesn't have.
    factory {
        TrackCustomPaywallImpression {
        }
    }
}
