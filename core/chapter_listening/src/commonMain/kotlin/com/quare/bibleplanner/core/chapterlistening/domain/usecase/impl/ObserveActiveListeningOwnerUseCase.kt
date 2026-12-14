package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: starting one pauses the other, which keeps its session to resume from, so the one that last took the audio
 * wins, paused or not. With no owner (the one that had it stopped, or none played yet) a paused episode wins over a
 * paused chapter, since the chapter can also be resumed from the reader.
 */
internal class ObserveActiveListeningOwnerUseCase(
    private val focusOwner: Flow<ListeningAudioOwner?>,
    private val hasChapterSession: Flow<Boolean>,
    private val hasEpisodeSession: Flow<Boolean>,
) : ObserveActiveListeningOwner {
    override fun invoke(): Flow<ListeningAudioOwner?> = combine(
        focusOwner,
        hasChapterSession,
        hasEpisodeSession,
    ) { owner, hasChapter, hasEpisode ->
        val owners = buildList {
            if (hasEpisode) add(ListeningAudioOwner.EPISODE)
            if (hasChapter) add(ListeningAudioOwner.CHAPTER)
        }
        owner?.takeIf(owners::contains) ?: owners.firstOrNull()
    }.distinctUntilChanged()
}
