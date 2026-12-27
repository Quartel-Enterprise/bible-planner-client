package com.quare.bibleplanner.windows.bridge.samplereading

import org.koin.core.Koin
import org.koin.core.module.Module

// Why: the reading the README's image shows (docs/store-listing-screenshots.md#the-readme-image), in a run of its own.
internal interface SampleReading {
    val modules: List<Module>

    suspend fun seed(koin: Koin)
}
