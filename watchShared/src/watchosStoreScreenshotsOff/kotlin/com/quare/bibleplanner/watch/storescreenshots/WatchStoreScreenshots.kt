package com.quare.bibleplanner.watch.storescreenshots

/*
 * Why: the twin of watchosStoreScreenshots' WatchStoreScreenshots, for a Debug app whose framework was built without
 * -Pbibleplanner.storeScreenshots=true, as the KMP plugin of the IDE does: the app still compiles, and only the README's
 * capture is refused.
 */
object WatchStoreScreenshots {
    @Throws(Exception::class)
    fun start() {
        error("This framework has no sample reading: build it with -Pbibleplanner.storeScreenshots=true")
    }
}
