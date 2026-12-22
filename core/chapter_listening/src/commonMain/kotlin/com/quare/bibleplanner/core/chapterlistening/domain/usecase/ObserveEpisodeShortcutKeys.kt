package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeShortcutKeys {
    operator fun invoke(): Flow<Map<String, List<String>>>
}
