package com.quare.bibleplanner.windows.bridge.appcheck

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken
import com.quare.bibleplanner.core.provider.appcheck.domain.service.LoadAppCheckToken

/*
 * Why: the app from the Microsoft Store proves itself by a key only the Store gives. The key lasts for weeks and a
 * token for an hour, so the next tokens come from the same key until the Store no longer vouches for it.
 */
internal class LoadStoreAppCheckToken(
    private val dataSource: WindowsAppCheckDataSource,
    private val requestStoreKey: suspend (ticket: String) -> String?,
) : LoadAppCheckToken {
    private var storeKey: String? = null

    override suspend fun invoke(): AppCheckToken {
        exchangeSavedKeyOrNull()?.let { token -> return token }
        // Why: saved before the exchange, so a server that fails now doesn't cost the Store another question.
        storeKey = checkNotNull(requestStoreKey(dataSource.fetchTicket())) { "The Microsoft Store gave no key" }
        return checkNotNull(exchangeSavedKeyOrNull()) { "The Microsoft Store doesn't vouch for the app" }
    }

    // Why: a key the Store refused once is never tried again.
    private suspend fun exchangeSavedKeyOrNull(): AppCheckToken? {
        val key = storeKey ?: return null
        val token = dataSource.exchangeOrNull(key)
        if (token == null) storeKey = null
        return token
    }
}
