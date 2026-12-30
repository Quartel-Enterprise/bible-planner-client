package com.quare.bibleplanner.core.devsignin.domain.provider

fun interface DevSignInSecretProvider {
    operator fun invoke(): String
}
