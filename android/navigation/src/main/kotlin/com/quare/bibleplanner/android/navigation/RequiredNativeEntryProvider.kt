package com.quare.bibleplanner.android.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey

/*
 * Why: :androidApp binds it to the native entries ServiceLoader finds (NativeEntryFactory), so AndroidAppRoot and the
 * main screen (MainEntry) draw every route and tab without depending on the :android:feature:* modules, and a route
 * with no native screen fails instead of showing nothing (docs/architecture/native-ui-migration.md).
 */
fun interface RequiredNativeEntryProvider {
    fun entryFor(key: NavKey): NavEntry<NavKey>
}
