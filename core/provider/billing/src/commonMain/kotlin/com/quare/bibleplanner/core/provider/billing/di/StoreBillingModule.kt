package com.quare.bibleplanner.core.provider.billing.di

import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.billing.data.repository.PendingPlanChangeRepositoryImpl
import com.quare.bibleplanner.core.provider.billing.domain.model.CheckoutKind
import com.quare.bibleplanner.core.provider.billing.domain.repository.PendingPlanChangeRepository
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ChangeSubscriptionPlan
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ChangeSubscriptionPlanUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPaymentPageUrl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPaymentPageUrlUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCaseImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsFreeUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsFreeUserUseCaseImpl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.KeepFailedPaymentCurrentUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveInstagramLinkVisible
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveInstagramLinkVisibleFromRemoteConfigUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUserUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObservePendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObservePendingPlanChangeUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.PurchasePlanReplacingCurrentUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ReopenCheckout
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserId
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserIdUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.UndoSubscriptionPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.usecase.UndoSubscriptionPlanChangeUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.FailedPaymentMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.StoreSubscriptionMapper
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: what the apps that buy through a store's own sheet (Android, iOS, the Mac) share, so they can't drift apart.
internal val storeBillingModule = module {
    single { CheckoutKind.STORE_SHEET }
    factoryOf(::ProPlanTypeMapper)
    factoryOf(::ManagementUrlMapper)
    factoryOf(::FailedPaymentMapper)
    factoryOf(::StoreSubscriptionMapper)
    factoryOf(::KeepFailedPaymentCurrentUseCase)
    factoryOf(::GetPaymentPageUrlUseCase).bind<GetPaymentPageUrl>()
    // Why: a store's own purchase sheet has no checkout to open again, so asking for one fails instead of passing.
    factory {
        ReopenCheckout { Result.failure(UnsupportedOperationException("A store purchase has no checkout to reopen")) }
    }
    factoryOf(::IsFreeUserUseCaseImpl).bind<IsFreeUserUseCase>()
    factoryOf(::GetSubscriptionStatusFlowUseCaseImpl).bind<GetSubscriptionStatusFlowUseCase>()
    factoryOf(::ObserveIsProUserUseCase).bind<ObserveIsProUser>()
    factoryOf(::SyncBillingUserIdUseCase).bind<SyncBillingUserId>()
    factoryOf(::ObserveInstagramLinkVisibleFromRemoteConfigUseCase).bind<ObserveInstagramLinkVisible>()
    singleOf(::PendingPlanChangeRepositoryImpl).bind<PendingPlanChangeRepository>()
    factoryOf(::PurchasePlanReplacingCurrentUseCase)
    factoryOf(::ChangeSubscriptionPlanUseCase).bind<ChangeSubscriptionPlan>()
    factoryOf(::UndoSubscriptionPlanChangeUseCase).bind<UndoSubscriptionPlanChange>()
    factoryOf(::ObservePendingPlanChangeUseCase).bind<ObservePendingPlanChange>()
}
