package com.quare.bibleplanner.core.chapterlistening.domain.usecase

fun interface AreEpisodesAvailable {
    operator fun invoke(): Boolean
}
