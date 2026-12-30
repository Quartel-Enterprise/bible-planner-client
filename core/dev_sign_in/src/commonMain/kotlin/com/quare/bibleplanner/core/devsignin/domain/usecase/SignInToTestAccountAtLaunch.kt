package com.quare.bibleplanner.core.devsignin.domain.usecase

fun interface SignInToTestAccountAtLaunch {
    operator fun invoke(accountName: String?)
}
