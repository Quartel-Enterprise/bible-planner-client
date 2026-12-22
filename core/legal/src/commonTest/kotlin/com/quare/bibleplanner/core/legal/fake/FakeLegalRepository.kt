package com.quare.bibleplanner.core.legal.fake

import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.repository.LegalRepository
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeLegalRepository(
    private val failures: Map<LegalPage, Exception> = emptyMap(),
) : LegalRepository {
    val documents = MutableStateFlow<Map<Pair<LegalPage, Language>, LegalDocument>>(emptyMap())
    val refreshes = mutableListOf<Pair<LegalPage, Language>>()

    override fun observeDocument(
        page: LegalPage,
        language: Language,
    ): Flow<LegalDocument?> = documents.map { it[page to language] }

    override suspend fun refreshDocument(
        page: LegalPage,
        language: Language,
    ): Result<Unit> {
        refreshes += page to language
        return failures[page]?.let { Result.failure(it) } ?: Result.success(Unit)
    }
}
