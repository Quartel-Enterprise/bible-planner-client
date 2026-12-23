package com.quare.bibleplanner.core.installattribution.di

import com.quare.bibleplanner.core.installattribution.data.AndroidInstallSourceReader
import com.quare.bibleplanner.core.installattribution.domain.usecase.ReadInstallReferrer
import com.quare.bibleplanner.core.installattribution.domain.usecase.ReadInstallSource
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformInstallAttributionModule: Module = module {
    // Why: a single one, so the install report and the billing sync share one read of the referrer.
    single { AndroidInstallSourceReader(androidContext()) }
    factory<ReadInstallReferrer> {
        val reader = get<AndroidInstallSourceReader>()
        ReadInstallReferrer { reader.readReferrer() }
    }
    factory<ReadInstallSource> {
        val reader = get<AndroidInstallSourceReader>()
        ReadInstallSource { reader.read() }
    }
}
