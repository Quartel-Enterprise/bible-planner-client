package com.quare.bibleplanner.core.provider.billing.domain.usecase

fun interface OpenUrl {
    operator fun invoke(url: String)
}
