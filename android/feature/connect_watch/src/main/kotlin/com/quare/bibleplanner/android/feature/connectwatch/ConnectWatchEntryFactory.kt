package com.quare.bibleplanner.android.feature.connectwatch

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute

internal class ConnectWatchEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = (key as? ConnectWatchNavRoute)?.toNavEntry()
}
