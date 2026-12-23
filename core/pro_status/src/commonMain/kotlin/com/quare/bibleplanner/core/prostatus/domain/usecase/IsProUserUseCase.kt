package com.quare.bibleplanner.core.prostatus.domain.usecase

fun interface IsProUserUseCase {
    suspend operator fun invoke(): Boolean
}
