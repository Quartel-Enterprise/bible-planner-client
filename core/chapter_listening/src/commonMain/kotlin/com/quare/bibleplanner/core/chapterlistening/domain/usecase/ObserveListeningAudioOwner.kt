package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import kotlinx.coroutines.flow.Flow

/*
 * Why: who last took the audio, null once that one stopped. ObserveActiveListeningOwner also asks whether the feature is
 * available for the Bible version selected now, which says nothing about a chapter already playing.
 */
fun interface ObserveListeningAudioOwner {
    operator fun invoke(): Flow<ListeningAudioOwner?>
}
