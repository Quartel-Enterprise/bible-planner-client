package com.quare.bibleplanner.core.books.data.datasource

import com.quare.bibleplanner.core.books.data.dto.SyncChapterDto
import com.quare.bibleplanner.core.provider.room.dao.VerseDao
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity

class BibleTextLocalDataSource(
    private val verseDao: VerseDao,
) {
    suspend fun getStoredChapterIds(
        versionId: String,
        chapterIds: List<Long>,
    ): Set<Long> = verseDao
        .getDownloadedChapterIds(
            versionId = versionId,
            chapterIds = chapterIds,
        ).toSet()

    suspend fun isChapterStored(
        versionId: String,
        chapterId: Long,
    ): Boolean = verseDao.countVersesByChapterAndVersion(
        chapterId = chapterId,
        versionId = versionId,
    ) > 0

    /*
     * Why: takes every chapter at hand in one write, because every write wakes every screen observing the
     * Bible tables and saving chapter by chapter made the app stutter during downloads. The verses the app
     * doesn't know are left out, so it returns how many texts it stored. A chapter with none of them keeps the text
     * it had.
     */
    suspend fun saveChapters(
        versionId: String,
        chaptersById: Map<Long, SyncChapterDto>,
    ): Int {
        if (chaptersById.isEmpty()) return 0
        val versesByChapter = verseDao
            .getVersesByChapterIds(chaptersById.keys.toList())
            .groupBy { it.chapterId }
        val verseTextEntities = chaptersById.flatMap { (chapterId, chapterDto) ->
            val existingVerses = versesByChapter[chapterId].orEmpty().associateBy { it.number }
            chapterDto.verses.mapNotNull { verseDto ->
                existingVerses[verseDto.number]?.let { verseEntity ->
                    VerseTextEntity(
                        verseId = verseEntity.id,
                        bibleVersionId = versionId,
                        text = verseDto.text,
                        heading = verseDto.heading,
                        id = 0,
                    )
                }
            }
        }
        if (verseTextEntities.isNotEmpty()) {
            val storedVerseIds = verseTextEntities.map { it.verseId }.toSet()
            verseDao.replaceChapterTexts(
                versionId = versionId,
                chapterIds = versesByChapter
                    .filterValues { verses -> verses.any { it.id in storedVerseIds } }
                    .keys
                    .toList(),
                verseTexts = verseTextEntities,
            )
        }
        return verseTextEntities.size
    }
}
