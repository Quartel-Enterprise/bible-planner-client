package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.getBookGroupTitles
import com.quare.bibleplanner.core.books.presentation.model.getBookTestamentTitles
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.books.presentation.model.readGroupTitle
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.readSynopsis

/*
 * Why: book names, book group titles and testament titles are the shared code's bundled strings, so the SwiftUI
 * screens load them from there, in the app's language: book names by BookId name, group titles by BookGroup.key and
 * testament titles by BookTestament name. Book synopses and the reading label of a day's passages (book names with
 * their chapters) come from there too.
 */
object NativeBookNames {
    /*
     * Why: these used to read Compose resources, which could fail; they keep suspend and @Throws so Swift's calls stay
     * as they are until these wrappers go with the Compose UI.
     */
    @Throws(Exception::class)
    suspend fun load(): Map<String, String> = getBookNames().mapKeys { (bookId, _) -> bookId.name }

    @Throws(Exception::class)
    suspend fun loadGroupTitles(): Map<String, String> = getBookGroupTitles().mapKeys { (group, _) ->
        getGroupKey(group)
    }

    @Throws(Exception::class)
    suspend fun loadTestamentTitles(): Map<String, String> = getBookTestamentTitles().mapKeys { (testament, _) ->
        testament.name
    }

    // Why: BookGroup is a sealed interface, which Swift sees as a protocol with no stable name to key by.
    fun getGroupKey(group: BookGroup): String = group.key

    // Why: a download's Live Activity names its book as it writes its text again in a new language, all at once.
    fun readBookName(bookId: String): String? = BookId.entries.find { book -> book.name == bookId }?.getBookName()

    // Why: a screen about one book reads only its name and group title instead of every book's.
    @Throws(Exception::class)
    suspend fun loadBookName(bookId: BookId): String = bookId.getBookName()

    @Throws(Exception::class)
    suspend fun loadGroupTitle(group: BookGroup): String = group.readGroupTitle()

    @Throws(Exception::class)
    suspend fun loadSynopsis(bookId: BookId): String = bookId.readSynopsis()

    // Why: the label the study is generated with, as the Compose sheet builds it ("Genesis 1-3, Mark 1").
    @Throws(Exception::class)
    suspend fun loadReadingLabel(passages: List<PassageModel>): String = passages.getReadingLabel()
}
