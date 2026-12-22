package com.quare.bibleplanner.core.chapterlistening.domain.usecase

fun interface SetEpisodeShortcutKeys {
    suspend operator fun invoke(keys: Map<String, List<String>>)
}
