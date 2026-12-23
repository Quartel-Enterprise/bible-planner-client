package com.quare.bibleplanner.core.provider.platform.di

import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory
import com.quare.bibleplanner.core.provider.platform.AndroidRequestInAppReview
import com.quare.bibleplanner.core.provider.platform.CurrentActivityProvider
import com.quare.bibleplanner.core.provider.platform.KeyboardShortcutsHelper
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import com.quare.bibleplanner.core.provider.platform.notification.AndroidNotificationPermissionDecision
import com.quare.bibleplanner.core.provider.platform.notification.AndroidNotificationPermissionRequester
import com.quare.bibleplanner.core.provider.platform.notification.AndroidNotificationPermissionStatusReader
import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionRequester
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal actual val platformReviewModule: Module = module {
    single<ReviewManager> { ReviewManagerFactory.create(androidContext()) }
    singleOf(::CurrentActivityProvider)
    singleOf(::KeyboardShortcutsHelper)
    factoryOf(::AndroidRequestInAppReview).bind<RequestInAppReview>()
}

internal actual val platformNotificationPermissionModule: Module = module {
    single { AndroidNotificationPermissionDecision(androidContext()) }
    factoryOf(::AndroidNotificationPermissionRequester).bind<NotificationPermissionRequester>()
    single {
        AndroidNotificationPermissionStatusReader(
            context = androidContext(),
            permissionDecision = get(),
        )
    }.bind<GetNotificationPermissionStatus>()
}
