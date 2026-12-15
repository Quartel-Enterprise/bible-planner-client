package com.quare.bibleplanner.core.books.presentation.model

import bibleplanner.core.books.generated.resources.Res
import bibleplanner.core.books.generated.resources.acts
import bibleplanner.core.books.generated.resources.general_epistles
import bibleplanner.core.books.generated.resources.gospels
import bibleplanner.core.books.generated.resources.historical_books
import bibleplanner.core.books.generated.resources.major_prophets
import bibleplanner.core.books.generated.resources.minor_prophets
import bibleplanner.core.books.generated.resources.new_testament
import bibleplanner.core.books.generated.resources.old_testament
import bibleplanner.core.books.generated.resources.pauline_epistles
import bibleplanner.core.books.generated.resources.pentateuch
import bibleplanner.core.books.generated.resources.revelation
import bibleplanner.core.books.generated.resources.wisdom_books
import bibleplanner.core.books.generated.strings.BundledStrings
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import org.jetbrains.compose.resources.StringResource

// Why: the models stay plain Kotlin for SwiftUI, which maps them to its own text; Compose reads the titles here.
val BookGroup.titleRes: StringResource
    get() = when (this) {
        BookGroup.Pentateuch -> Res.string.pentateuch
        BookGroup.HistoricalBooks -> Res.string.historical_books
        BookGroup.WisdomBooks -> Res.string.wisdom_books
        BookGroup.MajorProphets -> Res.string.major_prophets
        BookGroup.MinorProphets -> Res.string.minor_prophets
        BookGroup.Gospels -> Res.string.gospels
        BookGroup.Acts -> Res.string.acts
        BookGroup.PaulineEpistles -> Res.string.pauline_epistles
        BookGroup.GeneralEpistles -> Res.string.general_epistles
        BookGroup.Revelation -> Res.string.revelation
    }

val BookTestament.titleRes: StringResource
    get() = when (this) {
        BookTestament.OldTestament -> Res.string.old_testament
        BookTestament.NewTestament -> Res.string.new_testament
    }

// Why: the shared code and every native screen read the titles here, in the app's language, with no Compose resource.
fun BookGroup.readGroupTitle(): String = when (this) {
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
}.read()

fun BookTestament.readTestamentTitle(): String = when (this) {
    BookTestament.OldTestament -> BundledStrings.old_testament
    BookTestament.NewTestament -> BundledStrings.new_testament
}.read()

suspend fun getBookGroupTitles(): Map<BookGroup, String> = BookGroupMapper()
    .canonicalGroupOrder
    .associateWith { group -> group.readGroupTitle() }

suspend fun getBookTestamentTitles(): Map<BookTestament, String> = BookTestament.entries.associateWith { testament ->
    testament.readTestamentTitle()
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
