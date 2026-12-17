package com.quare.bibleplanner.core.provider.billing.di

import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreErrorMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStorePackageMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.MacStoreSubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.source.MacStoreCustomerInfoSource
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccount
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccountMac
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCaseImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.InitializeBillingUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsFreeUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsFreeUserUseCaseImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveInstagramLinkVisible
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveInstagramLinkVisibleFromRemoteConfigUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatusMacUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ReopenCheckout
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserId
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserIdUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpression
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: MacStoreBilling, the Swift side over RevenueCat's Apple SDK, is bound by initializeKoinForMacos.
actual val billingProviderModule = module {
    singleOf(::MacStoreCustomerInfoSource)
    factoryOf(::MacStoreErrorMapper)
    factoryOf(::MacStorePackageMapper)
    factoryOf(::MacStoreSubscriptionStatusMapper)
    factoryOf(::ProPlanTypeMapper)
    factoryOf(::ManagementUrlMapper)
    factoryOf(::GetOfferingsResultMacUseCase).bind<GetOfferingsResultUseCase>()
    factoryOf(::GetPurchaseResultMacUseCase).bind<GetPurchaseResultUseCase>()
    factoryOf(::GetRestorePurchaseResultMacUseCase).bind<GetRestorePurchaseResultUseCase>()
    // Why: StoreKit's own purchase sheet has no checkout to open again, so asking for one fails instead of passing.
    factory {
        ReopenCheckout { Result.failure(UnsupportedOperationException("A store purchase has no checkout to reopen")) }
    }
    factoryOf(::IsProUserMacUseCase).bind<IsProUserUseCase>()
    factoryOf(::IsFreeUserUseCaseImpl).bind<IsFreeUserUseCase>()
    factoryOf(::ObserveStoreSubscriptionStatusMacUseCase).bind<ObserveStoreSubscriptionStatus>()
    factoryOf(::GetSubscriptionStatusFlowUseCaseImpl).bind<GetSubscriptionStatusFlowUseCase>()
    factoryOf(::ObserveIsProUserUseCase).bind<ObserveIsProUser>()
    factoryOf(::BillingUserAccountMac).bind<BillingUserAccount>()
    factoryOf(::SyncBillingUserIdUseCase).bind<SyncBillingUserId>()
    // Why: RevenueCat's Apple SDK fetches the customer as soon as configureMacStoreBilling sets it up.
    factory {
        InitializeBillingUseCase {
        }
    }
    factoryOf(::ObserveInstagramLinkVisibleFromRemoteConfigUseCase).bind<ObserveInstagramLinkVisible>()
    // Why: RevenueCat's custom paywall impressions are a feature of its Kotlin SDK, which the Mac doesn't have.
    factory {
        TrackCustomPaywallImpression {
        }
    }
}
