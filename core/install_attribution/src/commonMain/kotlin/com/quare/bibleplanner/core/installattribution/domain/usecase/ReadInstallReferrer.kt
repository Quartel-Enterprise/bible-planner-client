package com.quare.bibleplanner.core.installattribution.domain.usecase

// Why: only Google Play hands the app the link an install came from; every other platform answers null.
fun interface ReadInstallReferrer {
    suspend operator fun invoke(): String?
}
