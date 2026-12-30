package com.quare.bibleplanner.core.devsignin.domain.usecase

fun interface IsTestSignInAvailable {
    operator fun invoke(): Boolean
}
