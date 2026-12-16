package com.quare.bibleplanner.core.chapterlistening.domain.usecase

fun interface SetEpisodeAutoPlayEnabled {
    suspend operator fun invoke(isEnabled: Boolean)
}
