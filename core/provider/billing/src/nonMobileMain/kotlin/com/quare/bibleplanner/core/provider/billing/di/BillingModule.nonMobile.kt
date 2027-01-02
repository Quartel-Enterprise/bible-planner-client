package com.quare.bibleplanner.core.provider.billing.di

import com.quare.bibleplanner.core.prostatus.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.billing.data.browser.SystemBrowserUrlOpener
import com.quare.bibleplanner.core.provider.billing.data.catalog.createWebSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.data.config.DesktopBillingConfigProvider
import com.quare.bibleplanner.core.provider.billing.data.datasource.AnonymousAppUserIdProvider
import com.quare.bibleplanner.core.provider.billing.data.datasource.AppUserIdProvider
import com.quare.bibleplanner.core.provider.billing.data.datasource.GetAnonymousAppUserId
import com.quare.bibleplanner.core.provider.billing.data.datasource.GetAppUserId
import com.quare.bibleplanner.core.provider.billing.data.datasource.RevenueCatRestDataSource
import com.quare.bibleplanner.core.provider.billing.data.datasource.RevenueCatRestDataSourceImpl
import com.quare.bibleplanner.core.provider.billing.data.datasource.createBillingHttpEngine
import com.quare.bibleplanner.core.provider.billing.data.datasource.createRevenueCatHttpClient
import com.quare.bibleplanner.core.provider.billing.data.mapper.EpochMillisMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.PriceFormatter
import com.quare.bibleplanner.core.provider.billing.data.mapper.ProEntitlementMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.PurchaseStoreMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.StorePackageMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.SubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.WebPurchaseLinkBuilder
import com.quare.bibleplanner.core.provider.billing.data.repository.DesktopBillingRepositoryImpl
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.BrowserCheckoutApp
import com.quare.bibleplanner.core.provider.billing.domain.model.CheckoutKind
import com.quare.bibleplanner.core.provider.billing.domain.model.UnsettledFreeStatusHolder
import com.quare.bibleplanner.core.provider.billing.domain.repository.DesktopBillingRepository
import com.quare.bibleplanner.core.provider.billing.domain.usecase.AwaitProEntitlementUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccount
import com.quare.bibleplanner.core.provider.billing.domain.usecase.BillingUserAccountDesktop
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ChangeSubscriptionPlan
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultDesktopUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPaymentPageUrl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPaymentPageUrlUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultDesktopUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultDesktopUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetRestorePurchaseResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCaseImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.InitializeBillingUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsFreeUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsFreeUserUseCaseImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserDesktopUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepSubscriptionStatusCurrentUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveInstagramLinkVisible
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObservePendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveStoreSubscriptionStatusDesktopUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenBrowserCheckoutUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenUrl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ReopenCheckout
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserId
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserIdUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncDesktopBillingUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.TrackCustomPaywallImpression
import com.quare.bibleplanner.core.provider.billing.domain.usecase.UndoSubscriptionPlanChange
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.utils.IsDebugBuild
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

actual val billingProviderModule = module {
    single { CheckoutKind.BROWSER_TAB }
    single<AppSubscriptionCatalog> { createWebSubscriptionCatalog() }
    // Why: the website changes and cancels a subscription in RevenueCat's customer portal, never through these.
    factory {
        ChangeSubscriptionPlan {
            Result.failure(
                UnsupportedOperationException("The website changes plans in its portal"),
            )
        }
    }
    factory {
        UndoSubscriptionPlanChange { Result.failure(UnsupportedOperationException("The website schedules no change")) }
    }
    factory { ObservePendingPlanChange { flowOf(null) } }
    // Why: the Windows app replaces it with its own.
    single { BrowserCheckoutApp.WEB }
    single {
        DesktopBillingConfigProvider(
            isDebugBuild = get<IsDebugBuild>()(),
            checkoutApp = get(),
        ).getConfig()
    }
    singleOf(::AnonymousAppUserIdProvider).bind<GetAnonymousAppUserId>()
    singleOf(::AppUserIdProvider).bind<GetAppUserId>()
    single<RevenueCatRestDataSource> {
        RevenueCatRestDataSourceImpl(
            httpClient = createRevenueCatHttpClient(
                config = get(),
                engine = createBillingHttpEngine(),
            ),
            getAppUserId = get(),
        )
    }
    singleOf(::UnsettledFreeStatusHolder)
    singleOf(::DesktopBillingRepositoryImpl).bind<DesktopBillingRepository>()
    factoryOf(::EpochMillisMapper)
    factoryOf(::PriceFormatter)
    factoryOf(::ProEntitlementMapper)
    factoryOf(::StorePackageMapper)
    factoryOf(::ProPlanTypeMapper)
    factoryOf(::ManagementUrlMapper)
    factoryOf(::FailedPaymentMapper)
    factoryOf(::GetPaymentPageUrlUseCase).bind<GetPaymentPageUrl>()
    factoryOf(::PurchaseStoreMapper)
    factoryOf(::SubscriptionStatusMapper)
    factoryOf(::WebPurchaseLinkBuilder)
    factoryOf(::SystemBrowserUrlOpener).bind<OpenUrl>()
    factoryOf(::AwaitProEntitlementUseCase)
    factoryOf(::OpenBrowserCheckoutUseCase).bind<ReopenCheckout>()
    factoryOf(::GetOfferingsResultDesktopUseCase).bind<GetOfferingsResultUseCase>()
    factoryOf(::GetPurchaseResultDesktopUseCase).bind<GetPurchaseResultUseCase>()
    factoryOf(::GetRestorePurchaseResultDesktopUseCase).bind<GetRestorePurchaseResultUseCase>()
    factoryOf(::IsProUserDesktopUseCase).bind<IsProUserUseCase>()
    factoryOf(::IsFreeUserUseCaseImpl).bind<IsFreeUserUseCase>()
    factoryOf(::ObserveStoreSubscriptionStatusDesktopUseCase).bind<ObserveStoreSubscriptionStatus>()
    factoryOf(::GetSubscriptionStatusFlowUseCaseImpl).bind<GetSubscriptionStatusFlowUseCase>()
    factoryOf(::ObserveIsProUserUseCase).bind<ObserveIsProUser>()
    factoryOf(::BillingUserAccountDesktop).bind<BillingUserAccount>()
    factoryOf(::SyncBillingUserIdUseCase)
    factoryOf(::KeepSubscriptionStatusCurrentUseCase)
    factoryOf(::SyncDesktopBillingUseCase).bind<SyncBillingUserId>()
    factory {
        InitializeBillingUseCase {
        }
    }
    factory {
        ObserveInstagramLinkVisible { flowOf(true) }
    }
    factory {
        TrackCustomPaywallImpression {
        }
    }
}
