package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.feature.read.domain.usecase.IsFirstReadingDownloadAutomatic
import org.koin.dsl.module

// Why: the first chapter someone opens downloads the version by itself, which the other apps wait to be asked for.
internal val windowsReaderModule = module {
    factory { IsFirstReadingDownloadAutomatic { true } }
}
