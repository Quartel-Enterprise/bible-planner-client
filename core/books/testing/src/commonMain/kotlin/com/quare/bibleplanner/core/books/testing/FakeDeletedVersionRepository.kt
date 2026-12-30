package com.quare.bibleplanner.core.books.testing

import com.quare.bibleplanner.core.books.domain.repository.DeletedVersionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeDeletedVersionRepository(
    hasDeletedVersion: Boolean,
) : DeletedVersionRepository {
    val hasDeletedVersion = MutableStateFlow(hasDeletedVersion)

    override fun observeHasDeletedVersion(): Flow<Boolean> = hasDeletedVersion

    override suspend fun setVersionDeleted() {
        hasDeletedVersion.value = true
    }
}
