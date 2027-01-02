package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.FindConnectionFailureCause
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest

internal class ObserveBibleVersionsFailureUseCase(
    private val repository: BibleVersionRepository,
    private val findConnectionFailureCause: FindConnectionFailureCause,
) : ObserveBibleVersionsFailure {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<ConnectionFailureCause?> = repository
        .observeLastFailure()
        .mapLatest { failure -> failure?.let { findConnectionFailureCause(it) } }
        .distinctUntilChanged()
}
