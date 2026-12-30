package com.quare.bibleplanner.core.provider.appcheck.domain.service

import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckToken

fun interface LoadAppCheckToken {
    suspend operator fun invoke(): AppCheckToken
}
