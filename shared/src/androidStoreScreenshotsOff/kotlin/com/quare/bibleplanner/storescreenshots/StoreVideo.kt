package com.quare.bibleplanner.storescreenshots

import android.content.Context
import org.koin.core.module.Module

/*
 * Why: the twin of androidStoreScreenshots' StoreVideo, which only a build with -Pbibleplanner.storeScreenshots=true
 * compiles. Every other APK, a release's included, gets this one, so it carries no seed. See docs/store-video.md.
 */
object StoreVideo {
    @Suppress("UNUSED_PARAMETER")
    fun createModules(context: Context): List<Module> = emptyList()

    fun seedOrOpen() {
        // Why: this build has no seed; the app starts as usual.
    }
}
