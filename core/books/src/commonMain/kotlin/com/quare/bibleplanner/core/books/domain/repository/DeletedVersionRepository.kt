package com.quare.bibleplanner.core.books.domain.repository

import kotlinx.coroutines.flow.Flow

/*
 * Why: a version whose download was deleted looks the same as one nobody ever downloaded, so this keeps that there was
 * one. On this device alone, as the downloads are.
 */
interface DeletedVersionRepository {
    fun observeHasDeletedVersion(): Flow<Boolean>

    suspend fun setVersionDeleted()
}
