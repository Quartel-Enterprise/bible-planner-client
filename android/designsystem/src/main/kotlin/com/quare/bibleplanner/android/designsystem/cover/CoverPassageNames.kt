package com.quare.bibleplanner.android.designsystem.cover

// Why: the first reference says the book, the next ones follow it as numbers alone.
fun createCoverPassageNames(
    bookName: String,
    references: List<String>,
): List<String> = references.mapIndexed { index, reference -> if (index == 0) "$bookName $reference" else reference }
