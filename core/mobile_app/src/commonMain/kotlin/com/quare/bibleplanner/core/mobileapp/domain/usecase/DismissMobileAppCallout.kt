package com.quare.bibleplanner.core.mobileapp.domain.usecase

fun interface DismissMobileAppCallout {
    suspend operator fun invoke()
}
