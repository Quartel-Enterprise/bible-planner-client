package com.quare.bibleplanner.core.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey

/*
 * Why: an app whose native toolkit draws every route binds this, so the root never builds the shared Compose
 * entries and a route without a native screen fails instead of falling back (docs/architecture/native-ui-migration.md).
 * Android's root (AndroidAppRoot) and main screen (MainEntry) read it; a graph without a native root, such as the
 * shared end-to-end flows, binds none.
 */
fun interface RequiredNativeEntryProvider {
    fun entryFor(key: NavKey): NavEntry<NavKey>
}
