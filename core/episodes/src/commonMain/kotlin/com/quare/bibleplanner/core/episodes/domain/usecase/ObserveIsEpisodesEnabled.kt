package com.quare.bibleplanner.core.episodes.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveIsEpisodesEnabled {
    operator fun invoke(): Flow<Boolean>
}
