package com.quare.bibleplanner.android.feature.bookdetails.cover

import com.quare.bibleplanner.android.designsystem.cover.createCoverPassageNames

// Why: it takes the place of each reference in the translated sentence, which is then cut there.
internal const val COVER_PASSAGE_MARK = "\uFFFC"

internal fun createCoverPassageParts(
    markedSentence: String,
    bookName: String,
    references: List<String>,
): List<CoverPassagePart> {
    val texts = markedSentence.split(COVER_PASSAGE_MARK)
    val names = createCoverPassageNames(
        bookName = bookName,
        references = references,
    )
    val links = references.zip(texts.drop(1)).flatMapIndexed { index, (reference, textAfter) ->
        val suffix = textAfter.takeWhile { !it.isWhitespace() }
        listOfNotNull(
            CoverPassagePart(
                text = names[index],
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
