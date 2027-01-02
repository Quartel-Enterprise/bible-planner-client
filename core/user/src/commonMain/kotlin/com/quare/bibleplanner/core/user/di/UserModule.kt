package com.quare.bibleplanner.core.user.di

import com.quare.bibleplanner.core.user.data.mapper.SessionUserMapper
import com.quare.bibleplanner.core.user.data.service.IntentionalLogoutMarkerImpl
import com.quare.bibleplanner.core.user.data.service.SessionLossRecorderImpl
import com.quare.bibleplanner.core.user.data.session.BackgroundSessionImpl
import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.BackgroundSession
import com.quare.bibleplanner.core.user.domain.service.IntentionalLogoutMarker
import com.quare.bibleplanner.core.user.domain.service.SessionLossRecorder
import com.quare.bibleplanner.core.user.domain.usecase.AwaitSessionRestored
import com.quare.bibleplanner.core.user.domain.usecase.AwaitSessionRestoredUseCase
import com.quare.bibleplanner.core.user.domain.usecase.CheckRemoteSessionState
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserIdUseCase
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOutUseCase
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedSession
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedSessionUseCase
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserIdUseCase
import com.quare.bibleplanner.core.user.domain.usecase.ObserveCurrentUser
import com.quare.bibleplanner.core.user.domain.usecase.ObserveCurrentUserUseCase
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledSession
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledSessionUseCase
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserIdUseCase
import com.quare.bibleplanner.core.user.domain.usecase.impl.CheckRemoteSessionStateUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val userModule = module {
    factoryOf(::SessionUserMapper)
    singleOf(::IntentionalLogoutMarkerImpl).bind<IntentionalLogoutMarker>()
    singleOf(::SessionLossRecorderImpl).bind<SessionLossRecorder>()
    factoryOf(::ObserveAuthenticatedUserIdUseCase).bind<ObserveAuthenticatedUserId>()
    factoryOf(::ObserveAuthenticatedSessionUseCase).bind<ObserveAuthenticatedSession>()
    factoryOf(::AwaitSessionRestoredUseCase).bind<AwaitSessionRestored>()
    factoryOf(::ObserveSettledSessionUseCase).bind<ObserveSettledSession>()
    factoryOf(::ObserveSettledUserIdUseCase).bind<ObserveSettledUserId>()
    factoryOf(::ObserveCurrentUserUseCase).bind<ObserveCurrentUser>()
    factoryOf(::GetAuthenticatedUserIdUseCase).bind<GetAuthenticatedUserId>()
    factoryOf(::IsSignedOutUseCase).bind<IsSignedOut>()
    factoryOf(::CheckRemoteSessionStateUseCase).bind<CheckRemoteSessionState>()
    singleOf(::FreshSessionRunner)
    factoryOf(::BackgroundSessionImpl).bind<BackgroundSession>()
}
