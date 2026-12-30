package com.quare.bibleplanner.e2e.harness

import com.quare.bibleplanner.core.books.data.datasource.BooksLocalDataSource
import com.quare.bibleplanner.core.books.data.mapper.FileNameToBookIdMapper
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.books.data.provider.BookMapsProvider
import com.quare.bibleplanner.core.provider.supabase.testing.FakeBibleStorage
import com.quare.bibleplanner.core.provider.supabase.testing.FakeStorageBible
import com.quare.bibleplanner.core.provider.supabase.testing.respondSignedOut
import io.ktor.client.engine.mock.MockEngine

private const val SIGNED_OUT_MESSAGE = "Signed out in the end-to-end tests"

// Stands in for the Supabase project. Storage serves the Bible versions of FakeBibles, the only
// content the app downloads before it can show a chapter, and every other endpoint answers as a
// signed-out user would see it: nothing to sync, nothing to show.
internal suspend fun fakeSupabaseEngine(): MockEngine {
    val verseCounts = loadVerseCounts()
    val storage = FakeBibleStorage(
        bibles = FakeBibles.versions.map { version ->
            FakeStorageBible(
                id = version.id,
                name = version.name,
                language = version.language,
                country = version.country,
            )
        },
        bookChapters = verseCounts.mapValues { (_, versesByChapter) -> versesByChapter.keys },
        verseTexts = { bibleId, bookDirectory, chapter ->
            val version = FakeBibles.versions.first { version -> version.id == bibleId }
            (1..verseCounts.getValue(bookDirectory).getValue(chapter)).map { verse ->
                FakeBibles.verseText(
                    version = version,
                    bookDirectory = bookDirectory,
                    chapter = chapter,
                    verse = verse,
                )
            }
        },
    )
    return MockEngine { request ->
        storage.respondOrNull(
            scope = this,
            request = request,
        ) ?: respondSignedOut(SIGNED_OUT_MESSAGE)
    }
}

// The number of verses in each chapter, by the book's directory in Storage, from the list the app seeds its database
// with. Every flow downloads a whole Bible before it starts, so Storage serves each book in one file, as the real one
// does, and no verse the app would drop: one request per chapter, or 176 verses in each, makes the download slow enough
// to outlast a flow's wait on a slow emulator.
private suspend fun loadVerseCounts(): Map<String, Map<Int, Int>> {
    val bookAbbreviationMapper = SupabaseBookAbbreviationMapper()
    return BooksLocalDataSource(FileNameToBookIdMapper(BookMapsProvider()))
        .getBooks()
        .associate { book ->
            bookAbbreviationMapper.map(book.id) to
                book.chapters.associate { chapter -> chapter.number to chapter.verses.size }
        }
}
