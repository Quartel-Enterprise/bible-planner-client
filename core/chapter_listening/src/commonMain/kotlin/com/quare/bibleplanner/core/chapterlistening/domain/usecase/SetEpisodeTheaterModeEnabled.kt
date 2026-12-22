package com.quare.bibleplanner.core.chapterlistening.domain.usecase

fun interface SetEpisodeTheaterModeEnabled {
    suspend operator fun invoke(isEnabled: Boolean)
}
