package com.quare.bibleplanner.android.feature.paymentfailed

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.NativeEntryFactory
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute

internal class PaymentFailedEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = (key as? PaymentFailedNavRoute)?.toNavEntry()
}
