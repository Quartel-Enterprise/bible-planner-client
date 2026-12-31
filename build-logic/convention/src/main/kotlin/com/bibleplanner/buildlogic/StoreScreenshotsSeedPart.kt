package com.bibleplanner.buildlogic

/**
 * A folder of the store captures' seed that more than one module compiles (docs/store-listing-screenshots.md): where it
 * is, from the repository's root, and what its files need that a module built on :shared's API may not have. A module
 * names the ones it compiles in [configureStoreScreenshotsSeed].
 *
 * A part names every library its files import, the ones :core:provider:supabase:testing exposes as its API too.
 */
enum class StoreScreenshotsSeedPart(
    internal val folder: String,
    internal val platforms: List<String>,
    internal val libraries: List<String>,
    internal val modules: List<String>,
) {
    /**
     * The sample every app's screens draw, on a fake Supabase that serves the reader's verses and the study
     * (StoreScreenshotsServer), as the end-to-end tests' does. Beyond the reading, it writes studies and chats, skips
     * the ads consent and dismisses the mobile app's callout.
     */
    SAMPLE(
        folder = "shared/src/storeScreenshots/kotlin",
        platforms = emptyList(),
        libraries = listOf(
            "ktor-client-mock",
            "kotlinx-serialization-json",
        ),
        modules = listOf(
            ":core:provider:supabase:testing",
            ":core:chapter_study",
            ":core:day_study",
            ":core:study_unlock",
            ":core:mobile_app",
        ),
    ),

    /** The plan, its days read and the clock, signed out on a Supabase session kept in memory. */
    READING(
        folder = "shared/src/storeScreenshotsReading/kotlin",
        platforms = listOf("supabase-bom"),
        libraries = listOf("supabase-auth"),
        modules = listOf(
            ":core:provider:supabase:testing",
            ":core:date",
        ),
    ),

    /** The Room database and the DataStore of its own a run on an Apple device starts on. */
    APPLE_STORAGE(
        folder = "shared/src/appleStoreScreenshotsStorage/kotlin",
        platforms = emptyList(),
        libraries = listOf("androidx-sqlite-bundled"),
        modules = listOf(":core:provider:data_store"),
    ),

    /** The states of the watch's screens that playing would take the server for, which :wearApp's captures draw too. */
    WATCH_SCREENS(
        folder = "core/watch/src/storeScreenshots/kotlin",
        platforms = emptyList(),
        libraries = listOf(
            "datastore",
            "datastore-preferences",
        ),
        modules = emptyList(),
    ),
}
