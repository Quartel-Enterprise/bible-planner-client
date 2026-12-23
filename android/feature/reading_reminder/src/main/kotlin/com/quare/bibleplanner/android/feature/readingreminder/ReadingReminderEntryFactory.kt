package com.quare.bibleplanner.android.feature.readingreminder

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.model.route.ReadingReminderNavRoute

internal class ReadingReminderEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = (key as? ReadingReminderNavRoute)?.toNavEntry()
}
