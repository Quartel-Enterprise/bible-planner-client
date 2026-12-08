package com.quare.bibleplanner.core.episodes.di

import com.google.firebase.appcheck.FirebaseAppCheck
import com.quare.bibleplanner.core.episodes.data.datasource.AndroidAppCheckTokenProvider
import com.quare.bibleplanner.core.episodes.domain.service.AppCheckTokenProvider
import org.koin.dsl.module

val androidEpisodesModule = module {
    single<AppCheckTokenProvider> { AndroidAppCheckTokenProvider(FirebaseAppCheck.getInstance()) }
}
