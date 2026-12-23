package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RecordChapterListeningUnlock
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class RecordChapterListeningUnlockUseCase(
    private val unlockRepository: ChapterListeningUnlockRepository,
) : RecordChapterListeningUnlock {
    // Why: like a failed access check, a failed write still lets the person listen to what they unlocked.
    override suspend fun invoke(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    ) {
        suspendRunCatching {
            unlockRepository.addUnlock(
                chapter = chapter,
                source = source,
            )
        }.onFailure { throwable -> Logger.e(throwable) { "Could not record the listening unlock of $chapter" } }
    }
}
