package com.quare.bibleplanner.feature.bibleversion.fake

import com.quare.bibleplanner.core.provider.room.entity.OutdatedChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity

internal class InMemoryVerseDao(
    private val verses: List<VerseEntity> = emptyList(),
    private val downloadedChapterIds: List<Long> = emptyList(),
) : ThrowingVerseDao() {
    val savedVerseTextBatches = mutableListOf<List<VerseTextEntity>>()

    private val outdatedChapterIds = mutableSetOf<Long>()

    private val currentChapterIds: Set<Long>
        get() {
            val savedVerseIds = savedVerseTextBatches.flatten().map { it.verseId }.toSet()
            val savedChapterIds = verses.filter { it.id in savedVerseIds }.map { it.chapterId }
            return (downloadedChapterIds + savedChapterIds).toSet() - outdatedChapterIds
        }

    override suspend fun countChaptersWithVersesByVersion(versionId: String): Int = currentChapterIds.size

    override suspend fun getDownloadedChapterIds(
        versionId: String,
        chapterIds: List<Long>,
    ): List<Long> = currentChapterIds.filter { it in chapterIds }

    // Only the chapters with verses, as the query that joins them does.
    override suspend fun markChaptersOutdated(versionId: String) {
        outdatedChapterIds += verses.map { it.chapterId }.filter { it in currentChapterIds }
    }

    override suspend fun getVersesByChapterIds(chapterIds: List<Long>): List<VerseEntity> =
        verses.filter { it.chapterId in chapterIds }

    override suspend fun deleteVerseTextsByChapters(
        versionId: String,
        chapterIds: List<Long>,
    ) {}

    override suspend fun unmarkOutdatedChapters(chapters: List<OutdatedChapterEntity>) {
        outdatedChapterIds -= chapters.map { it.chapterId }.toSet()
    }

    override suspend fun upsertVerseTexts(verseTexts: List<VerseTextEntity>) {
        savedVerseTextBatches += verseTexts
    }
}
