package com.quare.bibleplanner.feature.bibleversion.fake

import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao

internal class NoOpDeleteVerseDao : ThrowingVerseDao() {
    override suspend fun deleteVerseTextsByVersion(versionId: String) {}

    override suspend fun markChaptersOutdated(versionId: String) {}
}
