package com.quare.bibleplanner.core.books.domain.reference

// Why: a misspelled book is looked for by its name alone, and the chapter and verses typed after it then apply to the book found.
internal data class ScriptureReferenceText(
    val bookText: String,
    val reference: ParsedScriptureReference,
)
