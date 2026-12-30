package com.quare.bibleplanner.core.review.di

import com.quare.bibleplanner.core.review.data.ReviewPreferencesImpl
import com.quare.bibleplanner.core.review.domain.DayCelebration
import com.quare.bibleplanner.core.review.domain.ReviewPreferences
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.core.review.domain.usecase.IsReviewMomentCalm
import com.quare.bibleplanner.core.review.domain.usecase.ObserveReviewMoments
import com.quare.bibleplanner.core.review.domain.usecase.RequestReviewIfNeeded
import com.quare.bibleplanner.core.review.domain.usecase.ShouldRequestReview
import com.quare.bibleplanner.core.review.domain.usecase.StartReviewGracePeriod
import com.quare.bibleplanner.core.review.domain.usecase.impl.IsReviewMomentCalmUseCase
import com.quare.bibleplanner.core.review.domain.usecase.impl.ObserveReviewMomentsUseCase
import com.quare.bibleplanner.core.review.domain.usecase.impl.RequestReviewIfNeededUseCase
import com.quare.bibleplanner.core.review.domain.usecase.impl.ShouldRequestReviewUseCase
import com.quare.bibleplanner.core.review.domain.usecase.impl.StartReviewGracePeriodUseCase
import com.quare.bibleplanner.core.review.generated.ReviewBuildKonfig
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val reviewModule = module {
    singleOf(::ReviewPreferencesImpl).bind<ReviewPreferences>()
    singleOf(::ReviewSession)
    singleOf(::DayCelebration)
    factoryOf(::StartReviewGracePeriodUseCase).bind<StartReviewGracePeriod>()
    factoryOf(::ObserveReviewMomentsUseCase).bind<ObserveReviewMoments>()
    factoryOf(::IsReviewMomentCalmUseCase).bind<IsReviewMomentCalm>()

    factory<ShouldRequestReview> {
        ShouldRequestReviewUseCase(
            reviewPreferences = get(),
            hasCooldownElapsed = get(),
            appVersion = ReviewBuildKonfig.APP_VERSION,
        )
    }
    single<RequestReviewIfNeeded> {
        RequestReviewIfNeededUseCase(
            shouldRequestReview = get(),
            isReviewMomentCalm = get(),
            requestInAppReview = get(),
            reviewPreferences = get(),
            currentTimestampProvider = get(),
            appBackStack = get(),
            appForegroundStateHolder = get(),
            trackEvent = get(),
            appVersion = ReviewBuildKonfig.APP_VERSION,
        )
    }
}
