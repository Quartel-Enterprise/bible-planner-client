package com.quare.bibleplanner.android.feature.legal

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute

internal class LegalDocumentEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = (key as? LegalDocumentNavRoute)?.toNavEntry()
}
