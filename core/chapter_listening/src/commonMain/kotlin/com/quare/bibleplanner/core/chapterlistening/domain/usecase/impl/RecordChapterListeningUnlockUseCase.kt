package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RecordChapterListeningUnlock
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class RecordChapterListeningUnlockUseCase(
    private val unlockRepository: ChapterListeningUnlockRepository,
    private val dateProvider: ListeningDateProvider,
) : RecordChapterListeningUnlock {
    // Why: like a failed access check, a failed write still lets the person listen to what they unlocked.
    override suspend fun invoke(chapter: ChapterLocationModel) {
        suspendRunCatching {
            unlockRepository.addUnlockedChapter(
                date = dateProvider.today,
                chapter = chapter,
            )
        }.onFailure { throwable -> Logger.e(throwable) { "Could not record the listening unlock of $chapter" } }
    }
}
