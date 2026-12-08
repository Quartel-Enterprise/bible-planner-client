package com.quare.bibleplanner.core.provider.appcheck.di

import com.google.firebase.appcheck.FirebaseAppCheck
import com.quare.bibleplanner.core.provider.appcheck.AndroidAppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import org.koin.dsl.module

val androidAppCheckModule = module {
    single<AppCheckTokenProvider> { AndroidAppCheckTokenProvider(FirebaseAppCheck.getInstance()) }
}
