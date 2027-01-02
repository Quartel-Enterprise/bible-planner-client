package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.books.domain.repository.BibleDownloadFailureRepository
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

internal class ObserveBibleDownloadProblemUseCase(
    private val repository: BibleDownloadFailureRepository,
    private val findConnectionFailureCause: FindConnectionFailureCause,
) : ObserveBibleDownloadProblem {
    // Why: each platform's database and file system word a full device in their own exception, but in few phrases.
    private val fullStorageMessages = listOf("disk is full", "disk full", "no space left", "quotaexceeded")

    // Why: the diagnosis may ask the network, and the text that is already here doesn't wait for it.
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(versionId: String): Flow<BibleDownloadProblemModel?> = repository
        .observe(versionId)
        .transformLatest { failure ->
            emit(null)
            failure?.let { emit(findProblemOrNull(it)) }
        }.distinctUntilChanged()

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
