package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeTheaterModeEnabled {
    operator fun invoke(): Flow<Boolean>
}
