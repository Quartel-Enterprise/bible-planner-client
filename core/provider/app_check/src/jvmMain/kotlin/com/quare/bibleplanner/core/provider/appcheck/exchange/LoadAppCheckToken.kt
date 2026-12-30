package com.quare.bibleplanner.core.provider.appcheck.exchange

fun interface LoadAppCheckToken {
    suspend operator fun invoke(): AppCheckToken
}
