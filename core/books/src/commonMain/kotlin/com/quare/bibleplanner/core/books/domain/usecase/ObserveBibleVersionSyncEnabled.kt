package com.quare.bibleplanner.core.books.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveBibleVersionSyncEnabled {
    operator fun invoke(): Flow<Boolean>
}
