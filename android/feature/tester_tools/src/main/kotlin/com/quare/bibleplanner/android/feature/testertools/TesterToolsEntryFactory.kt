package com.quare.bibleplanner.android.feature.testertools

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute

internal class TesterToolsEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = (key as? TesterToolsNavRoute)?.toNavEntry()
}
