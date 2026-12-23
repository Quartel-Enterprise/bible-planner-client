package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.IsChapterOpenOnDevice
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.billing.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.utils.suspendRunCatching

// Why: what this device already knows costs no server call, so it also answers what runs by itself, like a prefetch.
internal class IsChapterOpenOnDeviceUseCase(
    private val isProUser: IsProUserUseCase,
    private val unlockRepository: ChapterListeningUnlockRepository,
) : IsChapterOpenOnDevice {
    // Why: like the access check, one that fails lets the person listen; the server still has the last word.
    override suspend fun invoke(chapter: ChapterLocationModel): Boolean = suspendRunCatching {
        isProUser() ||
            unlockRepository.loadIsUnlimitedToday() ||
            unlockRepository.loadTodayUnlocks().any { unlock -> unlock.chapter == chapter }
    }.onFailure { throwable -> Logger.e(throwable) { "Could not check if $chapter is open on this device" } }
        .getOrDefault(true)
}
