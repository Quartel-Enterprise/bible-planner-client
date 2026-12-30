package com.quare.bibleplanner.core.inappupdate.di

import com.quare.bibleplanner.core.inappupdate.data.PromptedVersionPreferencesImpl
import com.quare.bibleplanner.core.inappupdate.data.UpdatePromptPreferencesImpl
import com.quare.bibleplanner.core.inappupdate.domain.PromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptPreferences
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallDownloadedUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallUpdateInBackground
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsBackgroundWorkInProgress
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsUpdatePromptDue
import com.quare.bibleplanner.core.inappupdate.domain.usecase.RequestUpdatePromptIfNeeded
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ShowUpdatePrompt
import com.quare.bibleplanner.core.inappupdate.domain.usecase.impl.InstallDownloadedUpdateUseCase
import com.quare.bibleplanner.core.inappupdate.domain.usecase.impl.InstallUpdateInBackgroundUseCase
import com.quare.bibleplanner.core.inappupdate.domain.usecase.impl.IsBackgroundWorkInProgressUseCase
import com.quare.bibleplanner.core.inappupdate.domain.usecase.impl.IsUpdatePromptDueUseCase
import com.quare.bibleplanner.core.inappupdate.domain.usecase.impl.RequestUpdatePromptIfNeededUseCase
import com.quare.bibleplanner.core.inappupdate.domain.usecase.impl.ShowUpdatePromptUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val inAppUpdateModule = module {
    includes(platformInAppUpdateModule)
    singleOf(::UpdatePromptPreferencesImpl).bind<UpdatePromptPreferences>()
    singleOf(::PromptedVersionPreferencesImpl).bind<PromptedVersionPreferences>()
    singleOf(::InstallDownloadedUpdateUseCase).bind<InstallDownloadedUpdate>()
    singleOf(::InstallUpdateInBackgroundUseCase).bind<InstallUpdateInBackground>()
    factoryOf(::IsBackgroundWorkInProgressUseCase).bind<IsBackgroundWorkInProgress>()
    factoryOf(::IsUpdatePromptDueUseCase).bind<IsUpdatePromptDue>()
    factoryOf(::ShowUpdatePromptUseCase).bind<ShowUpdatePrompt>()
    singleOf(::RequestUpdatePromptIfNeededUseCase).bind<RequestUpdatePromptIfNeeded>()
}

internal expect val platformInAppUpdateModule: Module
