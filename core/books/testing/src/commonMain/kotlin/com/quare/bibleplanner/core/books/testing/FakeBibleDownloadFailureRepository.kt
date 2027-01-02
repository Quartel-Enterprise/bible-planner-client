package com.quare.bibleplanner.core.books.testing

import com.quare.bibleplanner.core.books.domain.repository.BibleDownloadFailureRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeBibleDownloadFailureRepository : BibleDownloadFailureRepository {
    val failures = MutableStateFlow<Map<String, Throwable>>(emptyMap())

    override fun observe(versionId: String): Flow<Throwable?> = failures.map { it[versionId] }

    override fun record(
        versionId: String,
        failure: Throwable,
    ) {
        failures.update { it + (versionId to failure) }
    }

    override fun clear(versionId: String) {
        failures.update { it - versionId }
    }
}
