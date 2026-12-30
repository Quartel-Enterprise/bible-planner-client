package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken

internal interface WindowsAppCheckDataSource {
    suspend fun fetchTicket(): String

    // Why: null when the Microsoft Store doesn't vouch for the key; anything else that goes wrong throws.
    suspend fun exchangeOrNull(storeKey: String): AppCheckToken?
}
