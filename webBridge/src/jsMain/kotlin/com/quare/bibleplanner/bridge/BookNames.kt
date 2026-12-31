@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.getBookGroupTitles
import com.quare.bibleplanner.core.books.presentation.model.getBookTestamentTitles
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.readSynopsis
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/*
 * Why: book names are bundled strings of the shared code, so React reads them from there instead of a copy of the 66
 * names per language.
 * id is the BookId name ("GEN", "FIRST_SA"), as the presenters give it.
 */
class JsBookName internal constructor(
    val id: String,
    val name: String,
)

/*
 * Why: book group and testament titles are bundled strings of the shared code like the book names. key is the
 * JsBookGroup key ("pentateuch") among groups, and the testament key ("old", "new") among testaments.
 */
class JsBookTitle internal constructor(
    val key: String,
    val title: String,
)

class JsBookTitles internal constructor(
    val groups: Array<JsBookTitle>,
    val testaments: Array<JsBookTitle>,
)

/*
 * Why: a suspend function can't cross into TypeScript, so the names arrive through a callback. locale is the tag
 * ("pt-BR") React keys its read by, so the names come in that language whatever was applied meanwhile. A failed read
 * logs and delivers no names, so a screen falls back instead of waiting forever; cancel() stops a read the screen no
 * longer needs.
 */
fun loadBookNames(
    locale: String,
    onLoaded: (Array<JsBookName>) -> Unit,
): JsWatch = loadOnce(
    what = "book names",
    read = {
        getBookNames(locale.toReadLanguage())
            .map { (bookId, name) ->
                JsBookName(
                    id = bookId.name,
                    name = name,
                )
            }.toTypedArray()
    },
    fallback = { emptyArray() },
    onLoaded = onLoaded,
)

// Why: like loadBookNames, a failed read logs and delivers no titles, so the screen falls back to its own text.
fun loadBookTitles(
    locale: String,
    onLoaded: (JsBookTitles) -> Unit,
): JsWatch = loadOnce(
    what = "book titles",
    read = {
        val language = locale.toReadLanguage()
        JsBookTitles(
            groups = getBookGroupTitles(language)
                .map { (group, title) ->
                    JsBookTitle(
                        key = group.key,
                        title = title,
                    )
                }.toTypedArray(),
            testaments = getBookTestamentTitles(language)
                .map { (testament, title) ->
                    JsBookTitle(
                        key = testament.toJsKey(),
                        title = title,
                    )
                }.toTypedArray(),
        )
    },
    fallback = {
        JsBookTitles(
            groups = emptyArray(),
            testaments = emptyArray(),
        )
    },
    onLoaded = onLoaded,
)

// Why: like loadBookNames, in the language of locale; bookId is the BookId name ("GEN"). A failed read delivers "".
fun loadBookSynopsis(
    bookId: String,
    locale: String,
    onLoaded: (String) -> Unit,
): JsWatch = loadOnce(
    what = "synopsis of $bookId",
    read = { BookId.valueOf(bookId).readSynopsis(locale.toReadLanguage()) },
    fallback = { "" },
    onLoaded = onLoaded,
)

// Why: React only passes its own locales; an unknown tag reads the app language rather than failing the read.
private fun String.toReadLanguage(): Language = toLanguageOrNull() ?: readAppLanguage()

// Why: internal, so a presenter reading one resource (the PIX QR code, a study label) shares this read and fallback.
internal fun <T> loadOnce(
    what: String,
    read: suspend () -> T,
    fallback: () -> T,
    onLoaded: (T) -> Unit,
): JsWatch {
    val scope = MainScope()
    scope.launch {
        val loaded = suspendRunCatching { read() }
            .onFailure { exception ->
                console.error("Could not read the $what from the shared resources", exception)
            }.getOrElse { fallback() }
        onLoaded(loaded)
    }
    return JsWatch { scope.cancel() }
}
