package com.quare.bibleplanner.core.books.data.repository

import com.quare.bibleplanner.core.books.domain.repository.BibleDownloadFailureRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class BibleDownloadFailureRepositoryImpl : BibleDownloadFailureRepository {
    private val failures = MutableStateFlow<Map<String, Throwable>>(emptyMap())

    override fun observe(versionId: String): Flow<Throwable?> = failures
        .map { current -> current[versionId] }
        .distinctUntilChanged()

    override fun record(
        versionId: String,
        failure: Throwable,
    ) {
        failures.update { current -> current + (versionId to failure) }
    }

    override fun clear(versionId: String) {
        failures.update { current -> current - versionId }
    }
}
