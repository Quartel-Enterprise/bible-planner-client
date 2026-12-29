package com.quare.bibleplanner.windows.bridge.appcheck

internal fun interface LoadAppCheckToken {
    suspend operator fun invoke(): AppCheckToken
}
