package com.quare.bibleplanner.android.feature.bookdetails.cover

// Why: it takes the place of each reference in the translated sentence, which is then cut there.
internal const val COVER_PASSAGE_MARK = "\uFFFC"

// Why: the first reference says the book, the next ones follow it as numbers alone.
internal fun createCoverPassageParts(
    markedSentence: String,
    bookName: String,
    references: List<String>,
): List<CoverPassagePart> {
    val texts = markedSentence.split(COVER_PASSAGE_MARK)
    val links = references.zip(texts.drop(1)).flatMapIndexed { index, (reference, textAfter) ->
        val suffix = textAfter.takeWhile { !it.isWhitespace() }
        listOfNotNull(
            CoverPassagePart(
                text = if (index == 0) "$bookName $reference" else reference,
                suffix = suffix,
                reference = reference,
            ),
            createTextPartOrNull(textAfter.drop(suffix.length)),
        )
    }
    return listOfNotNull(createTextPartOrNull(texts.first())) + links
}

private fun createTextPartOrNull(text: String): CoverPassagePart? = text.trim().takeIf(String::isNotEmpty)?.let {
    CoverPassagePart(
        text = it,
        suffix = "",
        reference = null,
    )
}
