package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import kotlinx.coroutines.flow.Flow

// Why: a chapter and an episode can both keep a paused session, and the roots show the mini player of only one of them.
fun interface ObserveActiveListeningOwner {
    operator fun invoke(): Flow<ListeningAudioOwner?>
}
