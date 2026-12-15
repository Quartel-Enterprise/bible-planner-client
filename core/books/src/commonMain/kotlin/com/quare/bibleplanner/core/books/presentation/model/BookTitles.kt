package com.quare.bibleplanner.core.books.presentation.model

import bibleplanner.core.books.generated.strings.BundledStrings
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage

// Why: the shared code and every native screen read the titles here, in the app's language, with no Compose resource.
fun BookGroup.readGroupTitle(): String = toGroupTitle().read()

fun BookTestament.readTestamentTitle(): String = toTestamentTitle().read()

fun getBookGroupTitles(): Map<BookGroup, String> = getBookGroupTitles(readAppLanguage())

// Why: like getBookNames(language), for React, which names the language its cache keys the read by.
fun getBookGroupTitles(language: Language): Map<BookGroup, String> = BookGroupMapper()
    .canonicalGroupOrder
    .associateWith { group -> group.toGroupTitle().get(language) }

fun getBookTestamentTitles(): Map<BookTestament, String> = getBookTestamentTitles(readAppLanguage())

fun getBookTestamentTitles(language: Language): Map<BookTestament, String> =
    BookTestament.entries.associateWith { testament -> testament.toTestamentTitle().get(language) }

private fun BookGroup.toGroupTitle(): BundledString = when (this) {
    BookGroup.Pentateuch -> BundledStrings.pentateuch
    BookGroup.HistoricalBooks -> BundledStrings.historical_books
    BookGroup.WisdomBooks -> BundledStrings.wisdom_books
    BookGroup.MajorProphets -> BundledStrings.major_prophets
    BookGroup.MinorProphets -> BundledStrings.minor_prophets
    BookGroup.Gospels -> BundledStrings.gospels
    BookGroup.Acts -> BundledStrings.acts
    BookGroup.PaulineEpistles -> BundledStrings.pauline_epistles
    BookGroup.GeneralEpistles -> BundledStrings.general_epistles
    BookGroup.Revelation -> BundledStrings.revelation
}

private fun BookTestament.toTestamentTitle(): BundledString = when (this) {
    BookTestament.OldTestament -> BundledStrings.old_testament
    BookTestament.NewTestament -> BundledStrings.new_testament
}

// Why: SwiftUI and React key the group titles by this, since a sealed interface reaches them with no stable name.
val BookGroup.key: String
    get() = when (this) {
        BookGroup.Pentateuch -> "pentateuch"
        BookGroup.HistoricalBooks -> "historical_books"
        BookGroup.WisdomBooks -> "wisdom_books"
        BookGroup.MajorProphets -> "major_prophets"
        BookGroup.MinorProphets -> "minor_prophets"
        BookGroup.Gospels -> "gospels"
        BookGroup.Acts -> "acts"
        BookGroup.PaulineEpistles -> "pauline_epistles"
        BookGroup.GeneralEpistles -> "general_epistles"
        BookGroup.Revelation -> "revelation"
    }
