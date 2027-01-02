package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.books.domain.repository.BibleDownloadFailureRepository
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest

internal class ObserveBibleDownloadProblemUseCase(
    private val repository: BibleDownloadFailureRepository,
    private val findConnectionFailureCause: FindConnectionFailureCause,
) : ObserveBibleDownloadProblem {
    // Why: each platform's database and file system word a full device in their own exception, but in few phrases.
    private val fullStorageMessages = listOf("disk is full", "disk full", "no space left", "quotaexceeded")

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(versionId: String): Flow<BibleDownloadProblemModel?> = repository
        .observe(versionId)
        .mapLatest { failure -> failure?.let { findProblemOrNull(it) } }

    private suspend fun findProblemOrNull(failure: Throwable): BibleDownloadProblemModel? =
        if (failure.isFullStorage()) {
            BibleDownloadProblemModel.NoStorage
        } else {
            findConnectionFailureCause(failure)?.let(BibleDownloadProblemModel::Connection)
        }

    private fun Throwable.isFullStorage(): Boolean = generateSequence(this) { it.cause }
        .take(MAX_CAUSES)
        .mapNotNull { cause -> cause.message?.lowercase() }
        .any { message -> fullStorageMessages.any(message::contains) }

    private companion object {
        const val MAX_CAUSES = 5
    }
}
