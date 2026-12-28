package com.quare.bibleplanner.feature.releasenotes.data.repository

import com.quare.bibleplanner.core.date.ObserveToday
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.room.dao.ReleaseNotesDao
import com.quare.bibleplanner.core.provider.room.relation.ReleaseNotesReleaseWithNotes
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.utils.version.VersionComparator
import com.quare.bibleplanner.feature.releasenotes.data.datasource.BundledReleaseNotesDataSource
import com.quare.bibleplanner.feature.releasenotes.data.datasource.ReleaseNotesRemoteDataSource
import com.quare.bibleplanner.feature.releasenotes.data.mapper.ReleaseNotesLanguageMapper
import com.quare.bibleplanner.feature.releasenotes.data.mapper.SavedReleaseNotesMapper
import com.quare.bibleplanner.feature.releasenotes.data.parser.ReleaseNotesFeedParser
import com.quare.bibleplanner.feature.releasenotes.domain.model.ReleaseNoteModel
import com.quare.bibleplanner.feature.releasenotes.domain.repository.ReleaseNotesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate

/*
 * Why: the notes come from the site's feed, so a note reworded or a version dated after a build shipped still reaches
 * it. The screen reads the last feed saved on the device, and the bundled files while there is none, so it never
 * waits on the network; a refresh replaces the saved feed only with one it could read.
 */
internal class ReleaseNotesRepositoryImpl(
    private val remoteDataSource: ReleaseNotesRemoteDataSource,
    private val bundledDataSource: BundledReleaseNotesDataSource,
    private val releaseNotesDao: ReleaseNotesDao,
    private val feedParser: ReleaseNotesFeedParser,
    private val savedReleaseNotesMapper: SavedReleaseNotesMapper,
    private val languageMapper: ReleaseNotesLanguageMapper,
    private val languageProvider: LanguageProvider,
    private val observeToday: ObserveToday,
) : ReleaseNotesRepository {
    // Why: each note tells how long ago its version came out, so a new day works them out again.
    override fun observeReleaseNotes(): Flow<List<ReleaseNoteModel>> = flow {
        val language = languageMapper.mapToCode(languageProvider.getAppLanguage())
        val bundledNotes = bundledDataSource.readReleaseNotes(language)
        emitAll(
            combine(
                releaseNotesDao.observeReleases(language),
                observeToday(),
            ) { saved, today ->
                mergeNotes(
                    saved = saved,
                    bundledNotes = bundledNotes,
                    today = today,
                )
            },
        )
    }

    /*
     * Why: the build may be ahead of the saved feed: the app was updated offline, or the site hasn't published the
     * installed version yet. The bundled notes of the versions above every saved one fill that gap.
     */
    private fun mergeNotes(
        saved: List<ReleaseNotesReleaseWithNotes>,
        bundledNotes: List<ReleaseNoteModel>,
        today: LocalDate,
    ): List<ReleaseNoteModel> {
        val savedNotes = savedReleaseNotesMapper.mapToModels(
            saved = saved,
            today = today,
        )
        val newestSavedVersion = saved.map { content -> content.release.version }.maxWithOrNull(VersionComparator)
        return if (savedNotes.isEmpty() || newestSavedVersion == null) {
            bundledNotes
        } else {
            savedNotes + bundledNotes.filter { note -> VersionComparator.compare(note.version, newestSavedVersion) > 0 }
        }
    }

    override suspend fun refreshReleaseNotes(): Result<Unit> = suspendRunCatching {
        val language = languageMapper.mapToCode(languageProvider.getAppLanguage())
        val releases = fetchReleases(
            feedLanguage = language,
            savedLanguage = language,
        ) ?: fetchEnglishReleases(language)
        if (releases != null) {
            releaseNotesDao.replaceReleases(
                language = language,
                releases = releases,
            )
        }
    }

    // Why: a feed with nothing for this platform counts as none, so it never empties the saved one.
    private suspend fun fetchReleases(
        feedLanguage: String,
        savedLanguage: String,
    ): List<ReleaseNotesReleaseWithNotes>? = remoteDataSource
        .fetchFeed(feedLanguage)
        ?.let(feedParser::parse)
        ?.let { releases ->
            savedReleaseNotesMapper.mapToEntities(
                language = savedLanguage,
                feedLanguage = feedLanguage,
                releases = releases,
            )
        }?.takeIf(List<ReleaseNotesReleaseWithNotes>::isNotEmpty)

    /*
     * Why: a language the site has no feed for reads the English one, kept under the language's own name. Not when
     * the device has that language's own feed saved: one request the site failed must not turn its notes into English.
     */
    private suspend fun fetchEnglishReleases(language: String): List<ReleaseNotesReleaseWithNotes>? {
        val savedFeedLanguage = releaseNotesDao.getFeedLanguage(language)
        val isOwnFeedSaved = savedFeedLanguage != null && savedFeedLanguage != ReleaseNotesLanguageMapper.ENGLISH_CODE
        return if (language == ReleaseNotesLanguageMapper.ENGLISH_CODE || isOwnFeedSaved) {
            null
        } else {
            fetchReleases(
                feedLanguage = ReleaseNotesLanguageMapper.ENGLISH_CODE,
                savedLanguage = language,
            )
        }
    }
}
