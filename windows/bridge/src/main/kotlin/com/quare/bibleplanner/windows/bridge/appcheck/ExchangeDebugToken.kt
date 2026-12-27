package com.quare.bibleplanner.windows.bridge.appcheck

internal fun interface ExchangeDebugToken {
    suspend operator fun invoke(): AppCheckToken
}
