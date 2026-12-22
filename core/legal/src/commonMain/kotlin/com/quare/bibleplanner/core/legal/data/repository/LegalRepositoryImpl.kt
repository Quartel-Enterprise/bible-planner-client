package com.quare.bibleplanner.core.legal.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.legal.data.datasource.LegalLocalDataSource
import com.quare.bibleplanner.core.legal.data.datasource.LegalRemoteDataSource
import com.quare.bibleplanner.core.legal.data.dto.SavedLegalTextDto
import com.quare.bibleplanner.core.legal.data.mapper.LegalLanguageMapper
import com.quare.bibleplanner.core.legal.data.model.LegalRemoteAnswer
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import com.quare.bibleplanner.core.legal.data.parser.LegalDocumentParser
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.repository.LegalRepository
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

internal class LegalRepositoryImpl(
    private val local: LegalLocalDataSource,
    private val remote: LegalRemoteDataSource,
    private val parser: LegalDocumentParser,
    private val languageMapper: LegalLanguageMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val dispatcher: CoroutineDispatcher,
) : LegalRepository {
    /*
     * Why: the launch's download and the screen's may ask for the same text at once; the second waits and finds it
     * fresh, so the site is asked once. One per page, so a page never waits for the other one's download.
     */
    private val refreshMutexes = LegalPage.entries.associateWith { Mutex() }

    // Why: the texts change a few times a year; a day keeps a change from waiting long without asking every launch.
    private val freshFor = 24.hours

    override fun observeDocument(
        page: LegalPage,
        language: Language,
    ): Flow<LegalDocument?> = local
        .observeText(
            toKey(
                page = page,
                language = language,
            ),
        ).map { saved -> saved?.markdown }
        .distinctUntilChanged()
        .map { markdown -> markdown?.let(parser::parse) }
        .flowOn(dispatcher)

    override suspend fun refreshDocument(
        page: LegalPage,
        language: Language,
    ): Result<Unit> = withContext(dispatcher) {
        refreshMutexes.getValue(page).withLock {
            suspendRunCatching {
                val key = toKey(
                    page = page,
                    language = language,
                )
                // Why: a saved text this version can't read shows nothing, so neither its date nor its ETag may keep it.
                val saved = local.getText(key)?.takeIf { parser.parse(it.markdown) != null }
                if (saved?.isFresh() != true) {
                    download(
                        key = key,
                        saved = saved,
                    )
                }
            }
        }
    }

    /*
     * Why: the site is asked with the saved text's ETag, so an unchanged text answers 304 with no body and only its
     * check time moves.
     */
    private suspend fun download(
        key: LegalTextKey,
        saved: SavedLegalTextDto?,
    ) {
        val text = fetchReadable(
            key = key,
            saved = saved,
        ) ?: fetchFallback(
            key = key,
            saved = saved,
        )
        local.saveText(
            key = key,
            text = checkNotNull(text) { "The site has no ${key.page.slug} to read" },
        )
    }

    /*
     * Why: only a text the app can read replaces the saved one, never an error page a proxy answered with. With nothing
     * saved in the language, one answered with anything else (a host's 200 for a missing file) still tries English.
     */
    private suspend fun fetchReadable(
        key: LegalTextKey,
        saved: SavedLegalTextDto?,
    ): SavedLegalTextDto? = when (
        val answer = remote.fetchMarkdown(
            key = key,
            etag = saved?.etag,
        )
    ) {
        is LegalRemoteAnswer.Text -> {
            val isReadable = parser.parse(answer.markdown) != null
            check(isReadable || saved?.languageCode != key.languageCode) {
                "The site answered a ${key.page.slug} the app can't read"
            }
            if (isReadable) {
                SavedLegalTextDto(
                    markdown = answer.markdown,
                    languageCode = key.languageCode,
                    etag = answer.etag,
                    checkedAt = currentTimestampProvider.getCurrentTimestamp(),
                )
            } else {
                null
            }
        }

        LegalRemoteAnswer.Unchanged -> saved?.copy(checkedAt = currentTimestampProvider.getCurrentTimestamp())

        LegalRemoteAnswer.Missing -> null
    }

    /*
     * Why: a language the site doesn't write the texts in keeps the English one under its own name, so the saved ETag
     * is English's and an unchanged English text answers 304 too.
     */
    private suspend fun fetchFallback(
        key: LegalTextKey,
        saved: SavedLegalTextDto?,
    ): SavedLegalTextDto? {
        val fallbackKey = toKey(
            page = key.page,
            language = Language.ENGLISH,
        )
        return if (key == fallbackKey) {
            null
        } else {
            fetchReadable(
                key = fallbackKey,
                saved = saved,
            )
        }
    }

    private fun toKey(
        page: LegalPage,
        language: Language,
    ): LegalTextKey = LegalTextKey(
        page = page,
        languageCode = languageMapper.map(language),
    )

    // Why: a clock set back since the last check never keeps a text from being checked again.
    private fun SavedLegalTextDto.isFresh(): Boolean {
        val elapsed = (currentTimestampProvider.getCurrentTimestamp() - checkedAt).milliseconds
        return elapsed >= Duration.ZERO && elapsed < freshFor
    }
}
