package com.quare.bibleplanner.core.covers.domain.usecase

fun interface SetCoverAnimationsEnabled {
    suspend operator fun invoke(isEnabled: Boolean)
}
